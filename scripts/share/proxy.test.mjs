// Run with: node --test scripts/share
// The proxy decides what the public link can reach, so these tests are strict about what it must NOT forward.
import assert from "node:assert/strict";
import http from "node:http";
import net from "node:net";
import { after, before, describe, it } from "node:test";
import { createProxy } from "./proxy.mjs";

const listen = (server) =>
  new Promise((resolve) => server.listen(0, "127.0.0.1", () => resolve(server.address().port)));

const get = (port, path, headers = {}) =>
  new Promise((resolve, reject) => {
    http
      .get({ host: "127.0.0.1", port, path, headers }, (res) => {
        let body = "";
        res.on("data", (chunk) => (body += chunk));
        res.on("end", () => resolve({ status: res.statusCode, body }));
      })
      .on("error", reject);
  });

describe("R-SEC-05 the public address", () => {
  let front, back, proxy, port;
  const backendSaw = [];

  before(async () => {
    front = http.createServer((req, res) => res.end("FRONT " + req.url));
    back = http.createServer((req, res) => {
      backendSaw.push(req.url);
      res.end("BACK " + req.url + " xff=" + req.headers["x-forwarded-for"]);
    });
    back.on("upgrade", (req, socket) => {
      backendSaw.push("UPGRADE " + req.url);
      socket.write("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n\r\nhello");
      socket.on("data", (data) => socket.write("echo:" + data));
    });
    const frontPort = await listen(front);
    const backPort = await listen(back);
    proxy = createProxy({ frontendPort: frontPort, backendPort: backPort });
    port = await listen(proxy);
  });

  after(() =>
    [front, back, proxy].forEach((s) => {
      s.closeAllConnections();
      s.close();
    }),
  );

  it("pages go to the website", async () => {
    assert.deepEqual(await get(port, "/"), { status: 200, body: "FRONT /" });
    assert.equal((await get(port, "/room/ABCDE")).body, "FRONT /room/ABCDE");
    assert.equal((await get(port, "/developers")).body, "FRONT /developers");
  });

  it("/api goes to the game server, with the caller's address added", async () => {
    const res = await get(port, "/api/rooms/ABCDE?x=1");
    assert.equal(res.status, 200);
    assert.match(res.body, /^BACK \/api\/rooms\/ABCDE\?x=1 xff=127\.0\.0\.1$/);
  });

  it("dev pages, the sandbox and the health endpoint are not reachable, however they are written", async () => {
    backendSaw.length = 0;
    const paths = [
      "/dev/sandbox", "/dev/console", "/dev/rooms/ABCDE/events", "/sandbox", "/sandbox/x",
      "/actuator/health", "/DEV/sandbox", "/%64ev/sandbox", "/%2564ev/sandbox", "//dev/sandbox",
      "/api/../dev/sandbox", "/api/%2e%2e/dev/sandbox", "/Sandbox", "/dev", "/actuator",
    ];
    for (const path of paths) {
      const res = await get(port, path);
      assert.equal(res.status, 404, `${path} should be blocked, got ${res.status} ${res.body}`);
    }
    assert.deepEqual(backendSaw, [], "the game server must not even be asked");
  });

  it("the socket at /ws is passed through, and nothing else may upgrade", async () => {
    const upgrade = (path) =>
      new Promise((resolve) => {
        const socket = net.connect(port, "127.0.0.1", () =>
          socket.write(`GET ${path} HTTP/1.1\r\nHost: x\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n\r\n`),
        );
        let seen = "";
        socket.on("data", (d) => (seen += d));
        socket.on("close", () => resolve(seen));
        setTimeout(() => {
          socket.destroy();
          resolve(seen);
        }, 400);
      });
    assert.match(await upgrade("/ws"), /^HTTP\/1\.1 101/);
    assert.equal(await upgrade("/_next/webpack-hmr"), "");
    assert.equal(await upgrade("/dev/ws"), "");
  });

  it("when the game server is down the visitor gets a plain 502, not a crash", async () => {
    const down = createProxy({ frontendPort: 1, backendPort: 1 });
    const p = await listen(down);
    assert.equal((await get(p, "/api/rooms")).status, 502);
    down.closeAllConnections();
    down.close();
  });
});
