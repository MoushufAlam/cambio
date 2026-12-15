import { afterEach, describe, expect, it, vi } from "vitest";
import { devToolsEnabled, makeStore } from "./index";
import { sessionEnded, sessionStarted } from "./roomSlice";

afterEach(() => vi.unstubAllEnvs());

describe("store", () => {
  it("Redux DevTools are off in a production build and on while developing", () => {
    vi.stubEnv("NODE_ENV", "production");
    expect(devToolsEnabled()).toBe(false);
    vi.stubEnv("NODE_ENV", "development");
    expect(devToolsEnabled()).toBe(true);
  });

  it("holds my session after creating or joining, and forgets it when I leave", () => {
    const store = makeStore();
    expect(store.getState().room.session).toBeNull();

    store.dispatch(sessionStarted({ code: "ABCDE", playerId: "p_1", token: "t" }));
    expect(store.getState().room.session?.playerId).toBe("p_1");

    store.dispatch(sessionEnded());
    expect(store.getState().room.session).toBeNull();
  });
});
