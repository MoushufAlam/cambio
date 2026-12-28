import { describe, expect, it } from "vitest";
import { playerView } from "@/test/fixtures";
import { slotAction, stackAction } from "./slotActions";

const power = (rank: string, viewed: string | null = null) => ({
  rank,
  playerId: "p_0",
  viewedPlayerId: viewed,
  viewedSlot: viewed ? 2 : 0,
});

describe("R-TURN-03 and R-STACK-02: what a click on a slot sends", () => {
  it("R-TURN-03 swap goes to my own occupied slots only", () => {
    const view = playerView({ phase: "AWAITING_PLACEMENT", allowedActions: ["SWAP", "DISCARD"] });
    expect(slotAction(view, "p_0", "p_0", 2, null)).toMatchObject({
      type: "SWAP",
      payload: { slot: 2 },
    });
    expect(slotAction(view, "p_0", "p_1", 2, null)).toBeNull();
  });

  it("R-TURN-08 an empty slot cannot be clicked", () => {
    const view = playerView({
      phase: "AWAITING_PLACEMENT",
      allowedActions: ["SWAP"],
      seats: [
        { playerId: "p_0", left: false, away: false, slots: [{ slot: 1, state: "EMPTY" }] },
        { playerId: "p_1", left: false, away: false, slots: [] },
      ],
    });
    expect(slotAction(view, "p_0", "p_0", 1, null)).toBeNull();
  });

  it("R-STACK-03 stacking carries the window id and only my own slots", () => {
    const view = playerView({
      phase: "STACK_WINDOW",
      allowedActions: ["STACK"],
      stackWindow: { id: 7, rank: "FOUR", stackable: true },
    });
    expect(stackAction(view, "p_0", "p_0", 3)).toMatchObject({ payload: { slot: 3, windowId: 7 } });
    expect(stackAction(view, "p_0", "p_1", 3)).toBeNull();
    // B-0004: the slot box itself never stacks.
    expect(slotAction(view, "p_0", "p_0", 3, null)).toBeNull();
  });

  it("nothing is clickable when the server allows nothing", () => {
    expect(slotAction(playerView(), "p_0", "p_0", 1, null)).toBeNull();
  });

  it("R-POWER-03 Queen looks at my own slot", () => {
    const view = playerView({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: power("QUEEN"),
    });
    expect(slotAction(view, "p_0", "p_0", 1, null)).toMatchObject({ payload: { slot: 1 } });
    expect(slotAction(view, "p_0", "p_1", 1, null)).toBeNull();
  });

  it("R-POWER-04 Jack looks at an opponent's slot", () => {
    const view = playerView({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: power("JACK"),
    });
    expect(slotAction(view, "p_0", "p_1", 4, null)).toMatchObject({
      payload: { targetPlayerId: "p_1", targetSlot: 4 },
    });
    expect(slotAction(view, "p_0", "p_0", 4, null)).toBeNull();
  });

  it("R-POWER-01 Ace: first an opponent's slot, then one of mine", () => {
    const first = playerView({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: power("ACE"),
    });
    expect(slotAction(first, "p_0", "p_1", 2, null)).toMatchObject({
      payload: { targetPlayerId: "p_1", targetSlot: 2 },
    });
    expect(slotAction(first, "p_0", "p_0", 2, null)).toBeNull();
    const second = { ...first, pendingPower: power("ACE", "p_1") };
    expect(slotAction(second, "p_0", "p_0", 3, null)).toMatchObject({ payload: { slot: 3 } });
    expect(slotAction(second, "p_0", "p_1", 3, null)).toBeNull();
  });

  it("R-POWER-02 King needs my slot first and then an opponent's", () => {
    const view = playerView({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: power("KING"),
    });
    expect(slotAction(view, "p_0", "p_0", 2, null)).toEqual({
      kind: "pick",
      label: "Swap your slot 2",
      slot: 2,
    });
    expect(slotAction(view, "p_0", "p_1", 3, null)).toBeNull();
    expect(slotAction(view, "p_0", "p_1", 3, 2)).toMatchObject({
      type: "USE_POWER",
      payload: { slot: 2, targetPlayerId: "p_1", targetSlot: 3 },
    });
  });
});
