import { act, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { seat } from "@/test/fixtures";
import type { PlayerView } from "@/types/game";
import { ANNOUNCE_MS, ResultsScreen } from "./ResultsScreen";

const view = {
  seats: [seat("p_0", 2, [1]), seat("p_1", 2, [1])],
  standings: null,
  lastRound: { roundNumber: 1, callerId: "p_1", cause: "CALLED", callerCorrect: true, players: [] },
} as unknown as PlayerView;

const show = (announce: boolean) =>
  render(
    <ResultsScreen view={view} names={{ p_1: "Ravi" }} announce={announce} onClose={() => {}}>
      <p>the leaderboard</p>
    </ResultsScreen>,
  );

describe("step 3.5 the end of a round", () => {
  afterEach(() => vi.useRealTimers());

  it("R-CAMBIO-06 says who called Cambio first, and brings the leaderboard 3 seconds later", () => {
    vi.useFakeTimers();
    show(true);
    expect(screen.getByRole("dialog")).toHaveTextContent("Ravi called Cambio");
    expect(screen.queryByText("the leaderboard")).toBeNull();

    act(() => vi.advanceTimersByTime(ANNOUNCE_MS - 1));
    expect(screen.queryByText("the leaderboard")).toBeNull();
    act(() => vi.advanceTimersByTime(1));

    expect(screen.getByText("the leaderboard")).toBeInTheDocument();
    expect(screen.getByRole("dialog")).toHaveTextContent("Ravi called Cambio");
  });

  it("R-CAMBIO-06 shows the leaderboard at once to someone who comes back later", () => {
    show(false);
    expect(screen.getByText("the leaderboard")).toBeInTheDocument();
  });
});
