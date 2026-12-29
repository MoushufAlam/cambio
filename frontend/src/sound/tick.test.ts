import { describe, expect, it } from "vitest";
import type { PlayerView } from "@/types/game";
import { tickFor } from "./tick";

const view = (over: Partial<PlayerView>) =>
  ({ phase: "TURN_START", currentPlayerId: "p_1", stackWindow: null, ...over }) as PlayerView;

describe("clock sound", () => {
  it("R-TURN-09 ticks in the last 10 seconds of my turn and sharper in the last 3", () => {
    expect(tickFor(view({}), "p_1", 11)).toBeNull();
    expect(tickFor(view({}), "p_1", 10)).toBe("tick");
    expect(tickFor(view({}), "p_1", 3)).toBe("hurry");
    expect(tickFor(view({}), "p_1", 0)).toBeNull();
    expect(tickFor(view({}), "p_1", null)).toBeNull();
  });

  it("R-TURN-09 is silent on somebody else's turn and at the results", () => {
    expect(tickFor(view({}), "p_2", 5)).toBeNull();
    expect(tickFor(view({ phase: "ROUND_OVER" }), "p_1", 5)).toBeNull();
  });

  it("R-STACK-07 stack time and the peek tick for everyone", () => {
    const stack = view({
      phase: "STACK_WINDOW",
      stackWindow: { id: "w", stackable: true } as never,
    });
    expect(tickFor(stack, "p_2", 4)).toBe("tick");
    expect(tickFor(view({ phase: "PEEK" }), "p_2", 2)).toBe("hurry");
  });
});
