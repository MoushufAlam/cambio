import { describe, expect, it } from "vitest";
import { seat } from "@/test/fixtures";
import { planDeal, planMoves } from "./plan";

const event = (type: string, data: Record<string, string> = {}) => ({ type, data });

describe("step 3.3 what each public event moves", () => {
  it("R-TURN-02 B-0009 a taken or drawn card goes to the holding spot, never into a slot", () => {
    const taken = planMoves([
      event("TOOK_DISCARD", { playerId: "p_1", rank: "FOUR", suit: "CLUBS" }),
    ]);
    expect(taken).toMatchObject([{ from: "discard", to: "held-p_1" }]);
    expect(planMoves([event("DREW_FROM_DECK", { playerId: "p_1" })])).toMatchObject([
      { to: "held-p_1" },
    ]);
  });

  it("R-TURN-03 a swap sends the held card into the slot and the old card, face up, to the discard pile", () => {
    const moves = planMoves([
      event("SWAPPED_INTO_SLOT", { playerId: "p_1", slot: "3", rank: "KING", suit: "CLUBS" }),
    ]);
    expect(moves).toEqual([
      { kind: "fly", from: "held-p_1", to: "slot-p_1-3", card: null, wait: 0 },
      {
        kind: "fly",
        from: "slot-p_1-3",
        to: "discard",
        card: { rank: "KING", suit: "CLUBS" },
        wait: 0,
      },
    ]);
  });

  it("R-SEC-02 a draw moves only a back: the event carries no card", () => {
    expect(planMoves([event("DREW_FROM_DECK", { playerId: "p_1" })])).toEqual([
      { kind: "fly", from: "deck", to: "held-p_1", card: null, wait: 0 },
    ]);
  });

  it("R-STACK-05 a wrong stack shakes the slot, and the penalty card arrives from the deck after it", () => {
    const moves = planMoves([
      event("WRONG_STACK_REVEALED", { playerId: "p_1", slot: "2", rank: "FOUR", suit: "HEARTS" }),
      event("PENALTY_CARD_DEALT", { playerId: "p_1", slot: "6" }),
    ]);
    expect(moves[0]).toEqual({ kind: "shake", at: "slot-p_1-2", wait: 0 });
    expect(moves[1]).toMatchObject({ kind: "fly", from: "deck", to: "slot-p_1-6", card: null });
  });

  it("R-POWER-07 a blind swap crosses two backs, and a look marks the slot for everyone", () => {
    const moves = planMoves([
      event("SLOTS_SWAPPED", { playerA: "p_0", slotA: "1", playerB: "p_1", slotB: "4" }),
      event("SLOT_LOOKED_AT", { viewerId: "p_0", ownerId: "p_1", slot: "4" }),
    ]);
    expect(moves.slice(0, 2)).toMatchObject([
      { from: "slot-p_0-1", to: "slot-p_1-4", card: null },
      { from: "slot-p_1-4", to: "slot-p_0-1", card: null },
    ]);
    expect(moves[2]).toEqual({ kind: "look", at: "slot-p_1-4", wait: 0 });
  });

  it("R-CAMBIO-06 the stack that empties a hand is announced at once, another stack is not", () => {
    const stacked = [
      event("CARD_STACKED", { playerId: "p_1", slot: "1", rank: "FOUR", suit: "CLUBS" }),
    ];
    expect(planMoves(stacked, [seat("p_1", 4, [1, 2, 3, 4])])).toContainEqual({
      kind: "banner",
      playerId: "p_1",
      about: "out",
      wait: 0,
    });
    expect(planMoves(stacked, [seat("p_1", 4, [1])]).some((m) => m.kind === "banner")).toBe(false);
  });

  it("skips the show when a flood of events means the page is catching up", () => {
    const flood = Array.from({ length: 11 }, () => event("DREW_FROM_DECK", { playerId: "p_1" }));
    expect(planMoves(flood)).toEqual([]);
    expect(planMoves(flood.slice(1))).toHaveLength(10);
  });

  it("R-SETUP-03 deals one card to each seat in turn and never takes longer than the limit", () => {
    const moves = planDeal([seat("p_0", 5), seat("p_1", 5, [2])], 0.07, 0.9);
    expect(moves.map((m) => (m.kind === "fly" ? m.to : ""))).toEqual([
      "slot-p_0-1",
      "slot-p_1-1",
      "slot-p_0-2",
      "slot-p_0-3",
      "slot-p_1-3",
      "slot-p_0-4",
      "slot-p_1-4",
      "slot-p_0-5",
      "slot-p_1-5",
    ]);
    const eight = planDeal(
      Array.from({ length: 8 }, (_, i) => seat(`p_${i}`, 5)),
      0.07,
      0.9,
    );
    expect(eight).toHaveLength(40);
    expect(Math.max(...eight.map((m) => m.wait))).toBeLessThanOrEqual(0.9 + 1e-9);
  });
});
