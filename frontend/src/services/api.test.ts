import { afterEach, describe, expect, it, vi } from "vitest";
import { api, ApiError } from "./api";

const reply = (status: number, body?: unknown) =>
  vi
    .fn()
    .mockResolvedValue(new Response(body === undefined ? null : JSON.stringify(body), { status }));

afterEach(() => vi.unstubAllGlobals());

describe("api", () => {
  it("R-ROOM-01 creates a room: POST /api/rooms with the name and settings as JSON", async () => {
    const fetchMock = reply(201, { code: "ABCDE", playerId: "p_1", token: "t" });
    vi.stubGlobal("fetch", fetchMock);

    const access = await api.createRoom("Asha", { rounds: 3, turnSeconds: 0 });

    expect(access.code).toBe("ABCDE");
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe("http://localhost:8080/api/rooms");
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual({
      name: "Asha",
      settings: { rounds: 3, turnSeconds: 0 },
    });
    expect(init.headers["Content-Type"]).toBe("application/json");
  });

  it("R-SEC-03 sends the secret token in a header, never in the URL", async () => {
    const fetchMock = reply(204);
    vi.stubGlobal("fetch", fetchMock);

    await api.leaveRoom("ABCDE", "secret-token");

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).not.toContain("secret-token");
    expect(init.headers["X-Player-Token"]).toBe("secret-token");
  });

  it("R-ROOM-03 joins with the code in the path and the name in the body", async () => {
    const fetchMock = reply(200, { code: "ABCDE", playerId: "p_2", token: "t2" });
    vi.stubGlobal("fetch", fetchMock);

    await api.joinRoom("ABCDE", "Ravi");

    expect(fetchMock.mock.calls[0][0]).toBe("http://localhost:8080/api/rooms/ABCDE/join");
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ name: "Ravi" });
  });

  it("turns the backend's problem body into an ApiError with its stable code", async () => {
    vi.stubGlobal(
      "fetch",
      reply(409, { status: 409, code: "ROOM_FULL", detail: "This room is full" }),
    );

    await expect(api.joinRoom("ABCDE", "Ravi")).rejects.toMatchObject({
      name: "ApiError",
      status: 409,
      code: "ROOM_FULL",
    });
  });

  it("an unreachable server becomes NETWORK, and an unreadable error body becomes UNKNOWN", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("fetch failed")));
    await expect(api.getRoom("ABCDE")).rejects.toMatchObject({ code: "NETWORK", status: 0 });

    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(new Response("<html>oops</html>", { status: 502 })),
    );
    await expect(api.getRoom("ABCDE")).rejects.toBeInstanceOf(ApiError);
    await expect(api.getRoom("ABCDE")).rejects.toMatchObject({ code: "UNKNOWN", status: 502 });
  });
});
