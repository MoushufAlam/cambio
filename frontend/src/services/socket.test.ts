import { afterEach, beforeEach, describe, expect, it, vi, type Mock } from "vitest";
import type { SocketCallbacks } from "./socket";

// A stand-in for the STOMP library: records how it was set up and lets the test act as the server.
const instances: FakeClient[] = [];

class FakeClient {
  config: Record<string, unknown>;
  active = false;
  connected = false;
  subscriptions: { destination: string; handler: (m: { body: string }) => void }[] = [];
  published: { destination: string; body: string }[] = [];
  deactivated = false;
  onConnect: () => void = () => {};
  onStompError: (frame: { headers: Record<string, string> }) => void = () => {};
  onWebSocketClose: () => void = () => {};

  constructor(config: Record<string, unknown>) {
    this.config = config;
    instances.push(this);
  }
  activate() {
    this.active = true;
  }
  deactivate() {
    this.active = false;
    this.deactivated = true;
    return Promise.resolve();
  }
  subscribe(destination: string, handler: (m: { body: string }) => void) {
    this.subscriptions.push({ destination, handler });
  }
  publish(message: { destination: string; body: string }) {
    this.published.push(message);
  }
  /** The server delivers a message to the subscription for this destination. */
  deliver(destination: string, body: unknown) {
    const text = typeof body === "string" ? body : JSON.stringify(body);
    this.subscriptions.find((s) => s.destination === destination)!.handler({ body: text });
  }
}

vi.mock("@stomp/stompjs", () => ({
  Client: FakeClient,
  ReconnectionTimeMode: { LINEAR: 0, EXPONENTIAL: 1 },
}));

const { createRoomSocket } = await import("./socket");

type Mocks = { [K in keyof SocketCallbacks]: Mock<SocketCallbacks[K]> };

function callbacks(): Mocks {
  return {
    onStatus: vi.fn<SocketCallbacks["onStatus"]>(),
    onRoomEvent: vi.fn<SocketCallbacks["onRoomEvent"]>(),
    onGameEvents: vi.fn<SocketCallbacks["onGameEvents"]>(),
    onView: vi.fn<SocketCallbacks["onView"]>(),
    onCommandError: vi.fn<SocketCallbacks["onCommandError"]>(),
    onRefused: vi.fn<SocketCallbacks["onRefused"]>(),
    onChat: vi.fn<SocketCallbacks["onChat"]>(),
    onChatHistory: vi.fn<SocketCallbacks["onChatHistory"]>(),
    onChatError: vi.fn<SocketCallbacks["onChatError"]>(),
  };
}

beforeEach(() => {
  instances.length = 0;
});
afterEach(() => vi.restoreAllMocks());

function open() {
  const cb = callbacks();
  const socket = createRoomSocket({ code: "ABCDE", token: "secret-token" }, cb);
  const client = instances[0];
  client.connected = true;
  client.onConnect();
  return { cb, socket, client };
}

describe("room socket", () => {
  it("R-SEC-03 puts the room and the token in the CONNECT headers, never in the address", () => {
    createRoomSocket({ code: "ABCDE", token: "secret-token" }, callbacks());
    const { config } = instances[0];

    expect(config.connectHeaders).toEqual({ room: "ABCDE", token: "secret-token" });
    expect(String(config.brokerURL)).toBe("ws://localhost:8080/ws");
    expect(String(config.brokerURL)).not.toContain("secret-token");
  });

  it("R-ROOM-04 reconnects by itself: 1 second first, then longer each time up to 15 seconds", () => {
    createRoomSocket({ code: "ABCDE", token: "t" }, callbacks());
    const { config } = instances[0];

    expect(config.reconnectDelay).toBe(1000);
    expect(config.maxReconnectDelay).toBe(15000);
    expect(config.reconnectTimeMode).toBe(1);
    expect(config.heartbeatIncoming).toBe(10000);
    expect(instances[0].active).toBe(true);
  });

  it("reports connecting, then connected, and subscribes to the room, the private view, errors and the current picture", () => {
    const cb = callbacks();
    createRoomSocket({ code: "ABCDE", token: "t" }, cb);
    expect(cb.onStatus).toHaveBeenLastCalledWith("connecting");

    instances[0].onConnect();

    expect(cb.onStatus).toHaveBeenLastCalledWith("connected");
    expect(instances[0].subscriptions.map((s) => s.destination)).toEqual([
      "/topic/room/ABCDE/events",
      "/user/queue/view",
      "/user/queue/errors",
      "/app/room/ABCDE/view",
      "/topic/room/ABCDE/chat",
      "/user/queue/chat-errors",
      "/app/room/ABCDE/chat",
    ]);
  });

  it("a reconnect subscribes again (the connect callback runs every time)", () => {
    const { client } = open();
    client.onConnect();

    expect(client.subscriptions).toHaveLength(14);
  });

  it("sorts what the server sends: lobby events, game events, my view, my refusals", () => {
    const { cb, client } = open();
    const lobby = { type: "PLAYER_JOINED", playerId: "p_1", room: { code: "ABCDE", version: 2 } };
    const game = { type: "GAME_EVENTS", version: 3, events: [{ type: "TURN_STARTED", data: {} }] };
    const view = { view: { version: 4 }, names: {}, waitEndsAtEpochMs: null, serverTimeEpochMs: 1 };
    const refusal = { commandId: "c1", code: "NOT_YOUR_TURN" };

    client.deliver("/topic/room/ABCDE/events", lobby);
    client.deliver("/topic/room/ABCDE/events", game);
    client.deliver("/user/queue/view", view);
    client.deliver("/app/room/ABCDE/view", view);
    client.deliver("/user/queue/errors", refusal);

    expect(cb.onRoomEvent).toHaveBeenCalledOnce();
    expect(cb.onRoomEvent).toHaveBeenCalledWith(lobby);
    expect(cb.onGameEvents).toHaveBeenCalledOnce();
    expect(cb.onGameEvents).toHaveBeenCalledWith(game);
    expect(cb.onView).toHaveBeenCalledTimes(2);
    expect(cb.onCommandError).toHaveBeenCalledWith(refusal);
  });

  it("ignores a message that is not valid JSON instead of breaking", () => {
    const { cb, client } = open();

    client.deliver("/topic/room/ABCDE/events", "{not json");
    client.deliver("/user/queue/view", "garbage");

    expect(cb.onRoomEvent).not.toHaveBeenCalled();
    expect(cb.onView).not.toHaveBeenCalled();
  });

  it("R-SEC-03 a final refusal (bad token, room gone, not allowed) stops reconnecting and says why", () => {
    for (const code of ["INVALID_TOKEN", "ROOM_NOT_FOUND", "NOT_ALLOWED"]) {
      instances.length = 0;
      const { cb, client } = open();

      client.onStompError({ headers: { message: code } });

      expect(cb.onRefused).toHaveBeenCalledWith(code);
      expect(cb.onStatus).toHaveBeenLastCalledWith("refused");
      expect(client.deactivated).toBe(true);
    }
  });

  it("another kind of server error does not give up", () => {
    const { cb, client } = open();

    client.onStompError({ headers: { message: "INTERNAL_ERROR" } });

    expect(cb.onRefused).not.toHaveBeenCalled();
    expect(client.deactivated).toBe(false);
  });

  it("a dropped connection shows as reconnecting while the library keeps trying", () => {
    const { cb, client } = open();

    client.onWebSocketClose();

    expect(cb.onStatus).toHaveBeenLastCalledWith("reconnecting");
  });

  it("R-SEC-03 once closed, a socket says nothing more: its late close message cannot hide the new connection", () => {
    const { cb, socket, client } = open();
    socket.close();
    cb.onStatus.mockClear();

    client.onWebSocketClose();
    client.deliver("/topic/room/ABCDE/events", { type: "PLAYER_JOINED", playerId: "p", room: {} });
    client.onStompError({ headers: { message: "INVALID_TOKEN" } });

    expect(client.deactivated).toBe(true);
    expect(cb.onStatus).not.toHaveBeenCalled();
    expect(cb.onRoomEvent).not.toHaveBeenCalled();
    expect(cb.onRefused).not.toHaveBeenCalled();
  });

  it("sends a command to the room's command address with a fresh id each time", () => {
    const { socket, client } = open();

    socket.send("START_GAME");
    socket.send("STACK", { slot: 2, windowId: 7 });

    const [first, second] = client.published.map((p) => JSON.parse(p.body));
    expect(client.published[0].destination).toBe("/app/room/ABCDE/command");
    expect(first).toMatchObject({ type: "START_GAME", payload: null });
    expect(second).toMatchObject({ type: "STACK", payload: { slot: 2, windowId: 7 } });
    expect(first.commandId).not.toBe(second.commandId);
    expect(first.commandId).toBeTruthy();
  });

  it("sends nothing while not connected", () => {
    const cb = callbacks();
    const socket = createRoomSocket({ code: "ABCDE", token: "t" }, cb);

    socket.send("START_GAME");

    expect(instances[0].published).toHaveLength(0);
  });
});

describe("chat over the socket", () => {
  it("R-CHAT-01 sends to the room's chat address and passes on what comes back", () => {
    const { cb, socket, client } = open();

    socket.say({ text: "hi" });
    client.deliver("/topic/room/ABCDE/chat", { id: 1, text: "hi" });
    client.deliver("/app/room/ABCDE/chat", { messages: [] });
    client.deliver("/user/queue/chat-errors", { commandId: "1", code: "RATE_LIMITED" });

    expect(client.published[0].destination).toBe("/app/room/ABCDE/chat");
    expect(JSON.parse(client.published[0].body)).toMatchObject({ text: "hi" });
    expect(cb.onChat).toHaveBeenCalledWith({ id: 1, text: "hi" });
    expect(cb.onChatHistory).toHaveBeenCalledWith({ messages: [] });
    expect(cb.onChatError).toHaveBeenCalledWith({ commandId: "1", code: "RATE_LIMITED" });
  });
});
