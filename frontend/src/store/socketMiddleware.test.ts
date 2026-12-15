import { beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "@/services/api";
import { loadSession, saveSession } from "@/services/session";
import { fakeSocketFactory } from "@/test/fakeSocket";
import { room } from "@/test/fixtures";
import { makeStore } from "./index";
import { sessionStarted } from "./roomSlice";
import { commandSent, connectRequested, disconnectRequested } from "./socketMiddleware";

function setup() {
  const fake = fakeSocketFactory();
  const store = makeStore({ socketFactory: fake.factory });
  store.dispatch(sessionStarted({ code: "ABCDE", playerId: "p_1", token: "tok" }));
  return { ...fake, store };
}

beforeEach(() => {
  vi.restoreAllMocks();
  vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha", "Ravi"]));
});

describe("socket middleware", () => {
  it("R-SEC-03 opens one socket for the room with my token when asked", () => {
    const { store, sockets } = setup();

    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    expect(sockets).toHaveLength(1);
    expect(sockets[0].room).toEqual({ code: "ABCDE", token: "tok" });
  });

  it("shows the connection status from the socket", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onStatus("connecting");
    expect(store.getState().connection.status).toBe("connecting");
    last().callbacks.onStatus("reconnecting");
    expect(store.getState().connection.status).toBe("reconnecting");
  });

  it("R-ROOM-04 reads the room again after every (re)connect, so nothing missed while offline stays missed", async () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onStatus("connected");
    await vi.waitFor(() => expect(store.getState().room.info?.players).toHaveLength(2));

    expect(api.getRoom).toHaveBeenCalledWith("ABCDE");
    last().callbacks.onStatus("reconnecting");
    last().callbacks.onStatus("connected");
    expect(api.getRoom).toHaveBeenCalledTimes(2);
  });

  it("R-ROOM-03 a lobby event updates the room, and an older one never replaces a newer one", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onRoomEvent({
      type: "PLAYER_JOINED",
      playerId: "p_2",
      room: room(["A", "B", "C"], { version: 5 }),
    });
    last().callbacks.onRoomEvent({
      type: "PLAYER_JOINED",
      playerId: "p_1",
      room: room(["A", "B"], { version: 4 }),
    });

    expect(store.getState().room.info?.players).toHaveLength(3);
    expect(store.getState().room.info?.version).toBe(5);
  });

  it("R-ROOM-05 when the server tells me I left, my saved seat is forgotten, the socket closes and the page is told why", () => {
    const { store, last } = setup();
    saveSession({ code: "ABCDE", playerId: "p_1", token: "tok" });
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onRoomEvent({
      type: "PLAYER_LEFT",
      playerId: "p_1",
      room: room(["A"], { version: 9 }),
    });

    expect(store.getState().connection.refusal).toEqual({ room: "ABCDE", reason: "REMOVED" });
    expect(last().closed).toBe(true);
    expect(loadSession("ABCDE")).toBeNull();
  });

  it("someone else leaving only updates the room", () => {
    const { store, last } = setup();
    saveSession({ code: "ABCDE", playerId: "p_1", token: "tok" });
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onRoomEvent({
      type: "PLAYER_LEFT",
      playerId: "p_2",
      room: room(["A", "B"], { version: 9 }),
    });

    expect(store.getState().connection.refusal).toBeNull();
    expect(last().closed).toBe(false);
    expect(loadSession("ABCDE")).not.toBeNull();
  });

  it("R-SEC-03 a final refusal from the server clears my saved seat and records the reason", () => {
    const { store, last } = setup();
    saveSession({ code: "ABCDE", playerId: "p_1", token: "tok" });
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    last().callbacks.onRefused("INVALID_TOKEN");

    expect(store.getState().connection).toEqual({
      status: "refused",
      refusal: { room: "ABCDE", reason: "INVALID_TOKEN" },
    });
    expect(loadSession("ABCDE")).toBeNull();
  });

  it("keeps my game view (never an older one), the public events, and my last refusal", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
    const view = (version: number) =>
      ({ view: { version }, names: {}, waitEndsAtEpochMs: null, serverTimeEpochMs: 1 }) as never;

    last().callbacks.onView(view(5));
    last().callbacks.onView(view(3));
    last().callbacks.onGameEvents({
      type: "GAME_EVENTS",
      version: 5,
      events: [{ type: "TURN_STARTED", data: {} }],
    });
    last().callbacks.onCommandError({ commandId: "c1", code: "NOT_YOUR_TURN" });

    const game = store.getState().game;
    expect(game.view?.view.version).toBe(5);
    expect(game.events).toEqual([{ type: "TURN_STARTED", data: {} }]);
    expect(game.lastError?.code).toBe("NOT_YOUR_TURN");
  });

  it("sends my commands through the socket", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));

    store.dispatch(commandSent({ type: "START_GAME" }));
    store.dispatch(commandSent({ type: "SWAP", payload: { slot: 3 } }));

    expect(last().sent).toEqual([
      { type: "START_GAME", payload: undefined },
      { type: "SWAP", payload: { slot: 3 } },
    ]);
  });

  it("disconnecting closes the socket and resets the connection", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
    last().callbacks.onStatus("connected");

    store.dispatch(disconnectRequested());

    expect(last().closed).toBe(true);
    expect(store.getState().connection).toEqual({ status: "idle", refusal: null });
  });

  it("R-ROOM-04 asking to connect again closes the old socket, and anything the old one says afterwards is ignored", () => {
    const { store, sockets } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
    sockets[1].callbacks.onStatus("connected");

    sockets[0].callbacks.onStatus("refused");
    sockets[0].callbacks.onRefused("INVALID_TOKEN");
    sockets[0].callbacks.onRoomEvent({
      type: "PLAYER_JOINED",
      playerId: "x",
      room: room(["Old"], { version: 99 }),
    });

    expect(sockets[0].closed).toBe(true);
    expect(store.getState().connection).toEqual({ status: "connected", refusal: null });
    expect(store.getState().room.info).toBeNull();
  });

  it("a refusal survives the socket being closed, so the page can still explain it, and a new connection starts clean", () => {
    const { store, last } = setup();
    store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
    last().callbacks.onRefused("INVALID_TOKEN");

    store.dispatch(disconnectRequested());
    expect(store.getState().connection.refusal).toEqual({ room: "ABCDE", reason: "INVALID_TOKEN" });
    expect(store.getState().connection.status).toBe("refused");

    store.dispatch(connectRequested({ code: "ZZZZZ", token: "other" }));
    expect(store.getState().connection).toEqual({ status: "idle", refusal: null });
  });

  it("a command sent with no socket does nothing", () => {
    const { store } = setup();

    expect(() => store.dispatch(commandSent({ type: "START_GAME" }))).not.toThrow();
  });
});
