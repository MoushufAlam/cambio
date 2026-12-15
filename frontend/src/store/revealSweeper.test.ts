import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { gameMessage } from "@/test/fixtures";
import { makeStore } from "./index";
import { viewReceived } from "./gameSlice";

describe("R-POWER-10 a seen card is deleted from the store when its time is up", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("R-POWER-10 the reveal is in the store until expiresAt and gone right after", () => {
    const store = makeStore();
    const expires = Date.now() + 10_000;
    const message = gameMessage({
      reveals: [
        {
          ownerId: "p_0",
          slot: 1,
          card: { rank: "QUEEN", suit: "CLUBS" },
          expiresAtEpochMs: expires,
        },
      ],
    });
    store.dispatch(viewReceived(message));
    expect(store.getState().game.view?.view.reveals).toHaveLength(1);
    vi.advanceTimersByTime(9_000);
    expect(store.getState().game.view?.view.reveals).toHaveLength(1);
    vi.advanceTimersByTime(1_200);
    expect(store.getState().game.view?.view.reveals).toHaveLength(0);
    expect(JSON.stringify(store.getState())).not.toContain("QUEEN");
  });

  it("R-POWER-10 uses the server clock: a browser clock that is behind still deletes on time", () => {
    const store = makeStore();
    const serverNow = Date.now() + 60_000; // the server is a minute ahead of this browser
    const message = gameMessage({
      reveals: [
        {
          ownerId: "p_0",
          slot: 2,
          card: { rank: "JACK", suit: "HEARTS" },
          expiresAtEpochMs: serverNow + 5_000,
        },
      ],
    });
    message.serverTimeEpochMs = serverNow;
    store.dispatch(viewReceived(message));
    vi.advanceTimersByTime(4_000);
    expect(store.getState().game.view?.view.reveals).toHaveLength(1);
    vi.advanceTimersByTime(1_200);
    expect(store.getState().game.view?.view.reveals).toHaveLength(0);
  });
});
