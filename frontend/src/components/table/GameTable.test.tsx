import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { gameMessage, seat } from "@/test/fixtures";
import type { PlayerView } from "@/types/game";
import { GameTable } from "./GameTable";

function setup(extra: Partial<PlayerView>, opts: { host?: boolean; wait?: number | null } = {}) {
  const onCommand = vi.fn();
  const game = gameMessage(extra, opts.wait ?? null);
  const utils = render(
    <GameTable
      game={game}
      events={[]}
      me="p_0"
      isHost={opts.host ?? false}
      clockOffsetMs={0}
      onCommand={onCommand}
    />,
  );
  return { onCommand, ...utils };
}

describe("step 2.6 the table in each state", () => {
  it("R-PEEK-01 peek: my two cards show as text with a countdown, nothing else is clickable", () => {
    setup(
      {
        phase: "PEEK",
        reveals: [
          {
            ownerId: "p_0",
            slot: 1,
            card: { rank: "SEVEN", suit: "HEARTS" },
            expiresAtEpochMs: Date.now() + 8000,
          },
          {
            ownerId: "p_0",
            slot: 2,
            card: { rank: "KING", suit: "CLUBS" },
            expiresAtEpochMs: Date.now() + 8000,
          },
        ],
      },
      { wait: Date.now() + 8000 },
    );
    expect(screen.getByRole("region", { name: "What you can see" })).toHaveTextContent(
      "7 of Hearts",
    );
    expect(screen.getByRole("region", { name: "What you can see" })).toHaveTextContent(
      "King of Clubs",
    );
    expect(screen.getByTestId("wait-seconds")).toHaveTextContent(/[78] s/);
    expect(screen.queryByRole("button", { name: /Draw|Swap|Stack/ })).toBeNull();
  });

  it("R-POWER-10 an expired reveal is not shown even if it is still in the data", () => {
    const { container } = setup({
      reveals: [
        {
          ownerId: "p_0",
          slot: 1,
          card: { rank: "SEVEN", suit: "HEARTS" },
          expiresAtEpochMs: Date.now() - 1,
        },
      ],
    });
    expect(container.innerHTML).not.toContain("7 of Hearts");
    expect(screen.queryByRole("region", { name: "What you can see" })).toBeNull();
  });

  it("R-TURN-02 my turn: Draw and Take the discard appear, Cambio only if the server allows it", async () => {
    const { onCommand } = setup({ allowedActions: ["DRAW_DECK", "TAKE_DISCARD", "STEP_AWAY"] });
    expect(screen.getByTestId("discard-top")).toHaveTextContent("3 of Hearts");
    expect(screen.queryByRole("button", { name: "Call Cambio" })).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Draw a card" }));
    expect(onCommand).toHaveBeenCalledWith("DRAW_DECK");
    await userEvent.click(screen.getByRole("button", { name: /Take the discard/ }));
    expect(onCommand).toHaveBeenCalledWith("TAKE_DISCARD");
  });

  it("R-CAMBIO-01 Call Cambio shows when the server lists it", async () => {
    const { onCommand } = setup({ allowedActions: ["DRAW_DECK", "TAKE_DISCARD", "CALL_CAMBIO"] });
    await userEvent.click(screen.getByRole("button", { name: "Call Cambio" }));
    expect(onCommand).toHaveBeenCalledWith("CALL_CAMBIO");
  });

  it("R-TURN-03 placement: the held card is shown and a click on my slot swaps", async () => {
    const { onCommand } = setup({
      phase: "AWAITING_PLACEMENT",
      heldCard: { card: { rank: "NINE", suit: "SPADES" }, fromDiscard: false },
      allowedActions: ["SWAP", "DISCARD"],
    });
    expect(screen.getByText(/You hold: 9 of Spades/)).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Throw it away" }));
    expect(onCommand).toHaveBeenCalledWith("DISCARD");
    await userEvent.click(screen.getByRole("button", { name: "Swap into slot 3" }));
    expect(onCommand).toHaveBeenCalledWith("SWAP", { slot: 3 });
  });

  it("R-TURN-04 a taken discard has no throw button", () => {
    setup({
      phase: "AWAITING_PLACEMENT",
      heldCard: { card: { rank: "NINE", suit: "SPADES" }, fromDiscard: true },
      allowedActions: ["SWAP"],
    });
    expect(screen.queryByRole("button", { name: "Throw it away" })).toBeNull();
  });

  it("R-POWER-02 King: pick my slot, then an opponent's slot, in one command", async () => {
    const { onCommand } = setup({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: { rank: "KING", playerId: "p_0", viewedPlayerId: null, viewedSlot: 0 },
    });
    expect(screen.getByRole("status")).toHaveTextContent(/King: first click one of your own slots/);
    await userEvent.click(screen.getByRole("button", { name: "Swap your slot 2" }));
    expect(onCommand).not.toHaveBeenCalled();
    expect(screen.getByRole("status")).toHaveTextContent(/swapping your slot 2/);
    await userEvent.click(screen.getByRole("button", { name: "Swap with slot 4" }));
    expect(onCommand).toHaveBeenCalledWith("USE_POWER", {
      slot: 2,
      targetPlayerId: "p_1",
      targetSlot: 4,
    });
  });

  it("R-POWER-05 the power can be skipped", async () => {
    const { onCommand } = setup({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: { rank: "JACK", playerId: "p_0", viewedPlayerId: null, viewedSlot: 0 },
    });
    await userEvent.click(screen.getByRole("button", { name: "Skip the power" }));
    expect(onCommand).toHaveBeenCalledWith("SKIP_POWER");
  });

  it("R-STACK-01 the stack window: my occupied slots are buttons, empty ones are not", async () => {
    const { onCommand } = setup({
      phase: "STACK_WINDOW",
      allowedActions: ["STACK"],
      stackWindow: { id: 9, rank: "FOUR", stackable: true },
      seats: [seat("p_0", 4, [2]), seat("p_1")],
    });
    expect(screen.queryByRole("button", { name: "Stack slot 2" })).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Stack slot 3" }));
    expect(onCommand).toHaveBeenCalledWith("STACK", { slot: 3, windowId: 9 });
  });

  it("R-STACK-10 B-0004 clicking the same box again after a swap does not stack it", async () => {
    const onCommand = vi.fn();
    const table = (extra: Partial<PlayerView>) => (
      <GameTable
        game={gameMessage(extra)}
        events={[]}
        me="p_0"
        isHost={false}
        clockOffsetMs={0}
        onCommand={onCommand}
      />
    );
    const { rerender } = render(table({ phase: "AWAITING_PLACEMENT", allowedActions: ["SWAP"] }));
    await userEvent.click(screen.getByRole("button", { name: "Swap into slot 3" }));
    rerender(
      table({
        phase: "STACK_WINDOW",
        allowedActions: ["STACK"],
        stackWindow: { id: 9, rank: "FOUR", stackable: true },
      }),
    );
    await userEvent.click(
      within(screen.getByRole("list", { name: "Hands" })).getAllByText("slot 3")[0],
    );
    expect(onCommand).toHaveBeenCalledTimes(1);
    expect(onCommand).not.toHaveBeenCalledWith("STACK", expect.anything());
  });

  it("R-STACK-10 B-0004 one press per slot per window: a second press costs no second penalty", async () => {
    const { onCommand } = setup({
      phase: "STACK_WINDOW",
      allowedActions: ["STACK"],
      stackWindow: { id: 9, rank: "FOUR", stackable: true },
    });
    const button = screen.getByRole("button", { name: "Stack slot 3" });
    await userEvent.dblClick(button);
    expect(onCommand).toHaveBeenCalledTimes(1);
  });

  it("R-STACK-08 stack time after a Queen is thrown: I can stack, and my power is locked until it ends", () => {
    setup({
      phase: "STACK_WINDOW",
      allowedActions: ["STACK"],
      stackWindow: { id: 4, rank: "QUEEN", stackable: true },
      pendingPower: { rank: "QUEEN", playerId: "p_0", viewedPlayerId: null, viewedSlot: 0 },
    });
    expect(screen.getByRole("status")).toHaveTextContent("You can use your Queen when it ends");
    expect(screen.getByRole("button", { name: "Stack slot 2" })).toBeEnabled();
    expect(screen.queryByRole("button", { name: /Look at your slot/ })).toBeNull();
    expect(screen.queryByRole("button", { name: "Skip the power" })).toBeNull();
  });

  it("R-STACK-08 once the power is unlocked the slots are for the power and nobody is offered Stack", () => {
    setup({
      phase: "AWAITING_POWER",
      allowedActions: ["USE_POWER", "SKIP_POWER"],
      pendingPower: { rank: "QUEEN", playerId: "p_0", viewedPlayerId: null, viewedSlot: 0 },
    });
    expect(screen.getByRole("button", { name: "Look at your slot 2" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Stack slot/ })).toBeNull();
  });

  it("R-STACK-08 look time after a Jack: I am told to remember it, and nothing offers to stack", () => {
    setup({
      phase: "STACK_WINDOW",
      allowedActions: ["STEP_AWAY"],
      stackWindow: { id: 5, rank: "JACK", stackable: false },
    });
    expect(screen.getByRole("status")).toHaveTextContent("Look time: remember the card");
    expect(screen.queryByRole("button", { name: /Stack/ })).toBeNull();
  });

  it("R-TURN-10 Skip turn shows at the start of my turn and sends it", async () => {
    const { onCommand } = setup({ allowedActions: ["DRAW_DECK", "SKIP_TURN"] });
    await userEvent.click(screen.getByRole("button", { name: "Skip turn" }));
    expect(onCommand).toHaveBeenCalledWith("SKIP_TURN");
  });

  it("R-TURN-04 after taking the discard by mistake I can put it back, which skips", async () => {
    const { onCommand } = setup({
      phase: "AWAITING_PLACEMENT",
      heldCard: { card: { rank: "NINE", suit: "SPADES" }, fromDiscard: true },
      allowedActions: ["SWAP", "SKIP_TURN"],
    });
    await userEvent.click(screen.getByRole("button", { name: "Put it back (skip turn)" }));
    expect(onCommand).toHaveBeenCalledWith("SKIP_TURN");
  });

  it("R-TURN-02 a card another player took from the discard pile shows by their name, not as mine", () => {
    const { container } = setup({
      phase: "AWAITING_PLACEMENT",
      currentPlayerId: "p_1",
      heldCard: { card: { rank: "NINE", suit: "SPADES" }, fromDiscard: true },
      allowedActions: ["STEP_AWAY"],
    });
    expect(screen.queryByText("In your hand")).toBeNull();
    expect(screen.queryByText(/You hold/)).toBeNull();
    expect(container.querySelector('[data-anchor="held-p_1"]')).toHaveTextContent("9 of Spades");
  });

  const ended = (cause: "CALLED" | "EMPTY_HAND") => ({
    phase: "ROUND_OVER" as const,
    scores: [
      { playerId: "p_0", cumulativeScore: 40 },
      { playerId: "p_1", cumulativeScore: 12 },
    ],
    lastRound: {
      roundNumber: 1,
      callerId: "p_1",
      cause,
      callerCorrect: true,
      players: [
        {
          playerId: "p_0",
          left: false,
          slots: [],
          total: 30,
          adjustment: 10,
          roundScore: 40,
          cumulativeScore: 40,
        },
        {
          playerId: "p_1",
          left: false,
          slots: [],
          total: 12,
          adjustment: 0,
          roundScore: 12,
          cumulativeScore: 12,
        },
      ],
    },
  });

  it("R-CAMBIO-06 a called Cambio and an emptied hand announce themselves differently", () => {
    const called = setup(ended("CALLED"));
    expect(screen.getByRole("dialog", { name: "Round results" })).toHaveTextContent("Cambio!");
    expect(screen.queryByText("Out of cards!")).toBeNull();
    called.unmount();
    setup(ended("EMPTY_HAND"));
    expect(screen.getByRole("dialog", { name: "Round results" })).toHaveTextContent(
      "Out of cards!",
    );
  });

  it("R-SCORE-06 the leaderboard lists the lowest total first, and can be closed and opened again", async () => {
    setup(ended("CALLED"));
    const rows = within(screen.getByRole("table", { name: "Scores" })).getAllByRole("row");
    expect(rows[1]).toHaveTextContent("Ravi");
    expect(rows[2]).toHaveTextContent("Asha");

    await userEvent.click(screen.getByRole("button", { name: "Back to the table" }));
    expect(screen.queryByRole("dialog")).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Show results" }));
    expect(screen.getByRole("dialog", { name: "Round results" })).toBeInTheDocument();
  });

  it("R-CAMBIO-06 a player with no cards left is marked on the table", () => {
    setup({ phase: "STACK_WINDOW", seats: [seat("p_0"), seat("p_1", 4, [1, 2, 3, 4])] });
    expect(screen.getByRole("listitem", { name: "Ravi's hand" })).toHaveTextContent("Out of cards");
    expect(screen.getByRole("listitem", { name: "Asha's hand" })).not.toHaveTextContent(
      "Out of cards",
    );
  });

  it("R-CAMBIO-04 round over: every hand is listed and only the host can start the next round", async () => {
    const lastRound = {
      roundNumber: 1,
      callerId: "p_1",
      cause: "CALLED" as const,
      callerCorrect: true,
      players: [
        {
          playerId: "p_0",
          left: false,
          slots: [{ slot: 1, card: { rank: "KING", suit: "SPADES" } }],
          total: 13,
          adjustment: 10,
          roundScore: 23,
          cumulativeScore: 23,
        },
        {
          playerId: "p_1",
          left: false,
          slots: [],
          total: 0,
          adjustment: 0,
          roundScore: 0,
          cumulativeScore: 0,
        },
      ],
    };
    const host = setup({ phase: "ROUND_OVER", lastRound }, { host: true });
    expect(screen.getByRole("region", { name: "Round summary" })).toHaveTextContent(
      "King of Spades",
    );
    expect(screen.getByRole("region", { name: "Round summary" })).toHaveTextContent(
      "Ravi called Cambio",
    );
    await userEvent.click(screen.getByRole("button", { name: "Start the next round" }));
    expect(host.onCommand).toHaveBeenCalledWith("NEXT_ROUND");
    host.unmount();
    setup({ phase: "ROUND_OVER", lastRound }, { host: false });
    expect(screen.queryByRole("button", { name: "Start the next round" })).toBeNull();
  });

  it("R-SEC-02 face-down slots show only a question mark: no rank, suit, label or attribute in the DOM", () => {
    const { container } = setup({ allowedActions: ["DRAW_DECK"] });
    const hands = screen.getByRole("list", { name: "Hands" });
    expect(hands.textContent).not.toMatch(/Hearts|Spades|Clubs|Diamonds|Ace|King|Queen|Jack/);
    expect(hands.textContent).toContain("?");
    const attributes = [...container.querySelectorAll("*")].flatMap((el) =>
      [...el.attributes].map((a) => `${a.name}=${a.value}`),
    );
    for (const text of attributes.filter((a) => /hearts|spades|clubs|diamonds/i.test(a))) {
      // The only place a card is named is the public discard pile, never a hand.
      expect(text).not.toMatch(/slot/i);
    }
    expect(hands.querySelectorAll("[data-rank],[data-suit],[data-card]")).toHaveLength(0);
  });
});
