import { afterEach, describe, expect, it, vi } from "vitest";
import { apiBase, socketUrl } from "./endpoint";

afterEach(() => vi.unstubAllEnvs());

describe("step 2.8 where the backend is", () => {
  it("defaults to the local backend", () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");
    delete process.env.NEXT_PUBLIC_API_URL;
    expect(apiBase()).toBe("http://localhost:8080");
    expect(socketUrl()).toBe("ws://localhost:8080/ws");
  });

  it("uses a configured address, and wss for https", () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "https://api.example.org");
    expect(apiBase()).toBe("https://api.example.org");
    expect(socketUrl()).toBe("wss://api.example.org/ws");
  });

  it("same-origin: relative requests and a socket on the page's own address", () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "same-origin");
    expect(apiBase()).toBe("");
    vi.stubGlobal("location", { protocol: "https:", host: "friends.trycloudflare.com" });
    expect(socketUrl()).toBe("wss://friends.trycloudflare.com/ws");
    vi.stubGlobal("location", { protocol: "http:", host: "localhost:8088" });
    expect(socketUrl()).toBe("ws://localhost:8088/ws");
    vi.unstubAllGlobals();
  });
});
