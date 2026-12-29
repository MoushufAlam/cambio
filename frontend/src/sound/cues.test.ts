import { describe, expect, it } from "vitest";
import { seat } from "@/test/fixtures";
import { cuesFor, dealCues } from "./cues";

const event = (type: string, data: Record<string, string> = {}) => ({ type, data });
const names = (...args: Parameters<typeof cuesFor>) => cuesFor(...args).map((c) => c.name);

describe("step 3.6 which sound each move makes", () => {
  it("R-TURN-09 rings only for my own turn", () => {
    expect(names([event("TURN_STARTED", { playerId: "p_0" })], "p_0", [])).toEqual(["turn"]);
    expect(names([event("TURN_STARTED", { playerId: "p_1" })], "p_0", [])).toEqual([]);
  });

  it("R-CAMBIO-06 a called Cambio and an emptied hand sound different", () => {
    expect(names([event("CAMBIO_CALLED", { playerId: "p_1" })], "p_0", [])).toEqual(["cambio"]);
    const stacked = [event("CARD_STACKED", { playerId: "p_1", slot: "1" })];
    expect(names(stacked, "p_0", [seat("p_1", 2, [1, 2])])).toEqual(["stack", "out"]);
    expect(names(stacked, "p_0", [seat("p_1", 2, [1])])).toEqual(["stack"]);
  });

  it("R-STACK-05 a wrong stack and its penalty card are heard in that order", () => {
    const cues = cuesFor([event("WRONG_STACK_REVEALED"), event("PENALTY_CARD_DEALT")], "p_0", []);
    expect(cues.map((c) => c.name)).toEqual(["wrong", "penalty"]);
    expect(cues[1].wait).toBeGreaterThan(cues[0].wait);
  });

  it("stays silent when a flood of events means the page is catching up", () => {
    const flood = Array.from({ length: 11 }, () => event("DREW_FROM_DECK"));
    expect(cuesFor(flood, "p_0", [])).toEqual([]);
  });

  it("a deal is at most ten flicks, spread over its time", () => {
    expect(dealCues(40, 0.9)).toHaveLength(10);
    expect(dealCues(4, 0.9)).toHaveLength(4);
    expect(Math.max(...dealCues(40, 0.9).map((c) => c.wait))).toBeLessThan(0.9);
  });
});
