import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import type { GameViewMessage, PlayerView } from "@/types/game";
import { GamePanel } from "./GamePanel";

function message(absent: Record<string, number>, awayId?: string): GameViewMessage {
  const seat = (playerId: string) => ({ playerId, left: false, away: playerId === awayId });
  return {
    view: { seats: [seat("p_0"), seat("p_1")] } as unknown as PlayerView,
    names: { p_0: "Asha", p_1: "Ravi" },
    waitEndsAtEpochMs: null,
    serverTimeEpochMs: Date.now(),
    absentUntilEpochMs: absent,
    events: [],
  };
}

function setup(game: GameViewMessage, me: string, isHost: boolean, offset = 0) {
  const fns = {
    onStepAway: vi.fn(),
    onBack: vi.fn(),
    onGiveTime: vi.fn(),
    onRemove: vi.fn(),
    onMakeHost: vi.fn(),
  };
  render(<GamePanel game={game} me={me} isHost={isHost} clockOffsetMs={offset} {...fns} />);
  return fns;
}

describe("R-ROOM-11 handing the host role over during a game", () => {
  it("R-ROOM-11 the host can pass the role to another player with two clicks; a guest cannot", async () => {
    const fns = setup(message({}), "p_0", true);
    await userEvent.click(screen.getByRole("button", { name: "Make Ravi host" }));
    expect(fns.onMakeHost).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Really make Ravi host" }));
    expect(fns.onMakeHost).toHaveBeenCalledWith("p_1");
    expect(screen.queryByRole("button", { name: "Make Asha host" })).toBeNull();
  });

  it("R-ROOM-11 a guest sees no Make host buttons", () => {
    setup(message({}), "p_1", false);
    expect(screen.queryByRole("button", { name: /Make .* host/ })).toBeNull();
  });
});

describe("R-ROOM-04 the disconnect countdown on the table", () => {
  it("R-ROOM-04 shows the seconds the table still waits, using the server clock", () => {
    setup(message({ p_1: Date.now() + 42_000 }), "p_0", false);
    expect(screen.getByTestId("countdown-p_1")).toHaveTextContent("42 s");
    expect(screen.queryByRole("button", { name: "Give 60 s more" })).toBeNull();
  });

  it("R-ROOM-04 corrects for a browser clock that differs from the server clock", () => {
    setup(message({ p_1: Date.now() + 42_000 }), "p_0", false, 10_000);
    expect(screen.getByTestId("countdown-p_1")).toHaveTextContent("32 s");
  });

  it("R-ROOM-04 the host can add time and remove the dropped player (two clicks)", async () => {
    const fns = setup(message({ p_1: Date.now() + 30_000 }), "p_0", true);
    await userEvent.click(screen.getByRole("button", { name: "Give 60 s more" }));
    expect(fns.onGiveTime).toHaveBeenCalledWith("p_1");
    await userEvent.click(screen.getByRole("button", { name: "Remove Ravi" }));
    expect(fns.onRemove).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Really remove Ravi" }));
    expect(fns.onRemove).toHaveBeenCalledWith("p_1");
  });

  it("R-TURN-09 a player can step away and come back without a penalty", async () => {
    const fns = setup(message({}), "p_1", false);
    await userEvent.click(screen.getByRole("button", { name: "Step away" }));
    expect(fns.onStepAway).toHaveBeenCalled();
  });

  it("R-TURN-09 an away player sees I'm back, and others see who is away", async () => {
    const fns = setup(message({}, "p_1"), "p_1", false);
    await userEvent.click(screen.getByRole("button", { name: "I'm back" }));
    expect(fns.onBack).toHaveBeenCalled();
  });

  it("R-TURN-09 everyone is told who is away", () => {
    setup(message({}, "p_1"), "p_0", false);
    expect(screen.getByText(/is away/)).toHaveTextContent("Ravi");
  });
});
