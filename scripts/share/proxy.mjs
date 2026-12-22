// One public address for the game (step 2.8). It sends pages to the website, /api and /ws to the game
// server, and refuses everything meant for development. No dependencies: Node's own modules only.
//
//   node scripts/share/proxy.mjs --listen 8088 --frontend 3100 --backend 8081
import http from "node:http";
import net from "node:net";
import { fileURLToPath } from "node:url";

const HOST = "127.0.0.1";

// Never reachable from outside: the dev console and event log, the sandbox page, the health endpoint.
const BLOCKED = /^\/(dev|sandbox|actuator)(\/|$)/i;
const BACKEND = /^\/(api|ws)(\/|$)/;

/** The path as the servers behind will read it: dots resolved, percent signs decoded (twice, to be safe). */
function canonical(rawUrl) {
  let path = new URL(rawUrl, "http://x").pathname;
  for (let i = 0; i < 3; i++) {
    try {
      const decoded = decodeURIComponent(path);
      if (decoded === path) break;
      path = new URL(decoded, "http://x").pathname;
    } catch {
      return null;
    }
  }
  return path.replace(/\/{2,}/g, "/");
}

function route(rawUrl) {
  const raw = rawUrl.split("?")[0];
  const path = canonical(rawUrl);
  if (path === null || BLOCKED.test(path) || BLOCKED.test(raw.replace(/\/{2,}/g, "/"))) return "blocked";
  return BACKEND.test(path) && BACKEND.test(raw) ? "backend" : "frontend";
}

export function createProxy({ frontendPort, backendPort }) {
  const forwardedFor = (req) =>
    [req.headers["x-forwarded-for"], req.socket.remoteAddress].filter(Boolean).join(", ");

  const server = http.createServer((req, res) => {
    const target = route(req.url);
    if (target === "blocked") {
      res.writeHead(404, { "Content-Type": "text/plain" });
      res.end("Not found");
      return;
    }
    const upstream = http.request(
      {
        host: HOST,
        port: target === "backend" ? backendPort : frontendPort,
        method: req.method,
        path: req.url,
        headers: { ...req.headers, "x-forwarded-for": forwardedFor(req) },
      },
      (answer) => {
        res.writeHead(answer.statusCode, answer.headers);
        answer.pipe(res);
      },
    );
    upstream.on("error", () => {
      if (!res.headersSent) res.writeHead(502, { "Content-Type": "text/plain" });
      res.end("The game is not reachable right now");
    });
    req.pipe(upstream);
  });

  // Only the game's own socket may be upgraded. The website's development socket and everything else is dropped.
  server.on("upgrade", (req, socket, head) => {
    if (route(req.url) !== "backend" || !/^\/ws(\/|\?|$)/.test(req.url)) {
      socket.destroy();
      return;
    }
    const upstream = net.connect(backendPort, HOST, () => {
      const lines = [`${req.method} ${req.url} HTTP/1.1`];
      for (let i = 0; i < req.rawHeaders.length; i += 2) {
        if (req.rawHeaders[i].toLowerCase() !== "x-forwarded-for") lines.push(`${req.rawHeaders[i]}: ${req.rawHeaders[i + 1]}`);
      }
      lines.push(`x-forwarded-for: ${forwardedFor(req)}`);
      upstream.write(lines.join("\r\n") + "\r\n\r\n");
      if (head.length) upstream.write(head);
      socket.pipe(upstream);
      upstream.pipe(socket);
    });
    upstream.on("error", () => socket.destroy());
    socket.on("error", () => upstream.destroy());
    socket.on("close", () => upstream.destroy());
  });

  return server;
}

// Started directly: node proxy.mjs --listen 8088 --frontend 3100 --backend 8081
if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const arg = (name, fallback) => {
    const i = process.argv.indexOf(`--${name}`);
    return i > 0 ? Number(process.argv[i + 1]) : fallback;
  };
  const listen = arg("listen", 8088);
  createProxy({ frontendPort: arg("frontend", 3100), backendPort: arg("backend", 8081) }).listen(listen, HOST, () =>
    console.log(`Proxy on http://${HOST}:${listen}`),
  );
}
