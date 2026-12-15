import { act, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, api } from "@/services/api";
import { saveSession } from "@/services/session";
import type { RoomInfo } from "@/types/api";
import { RoomPage } from "./RoomPage";

const settings = {
  rounds: 3,
  minCircles: 1,
  peekSeconds: 8,
  stackSeconds: 5,
  powerSeconds: 12,
  turnSeconds: 60,
  wrongCambioPenalty: 20,
  correctCambioOthersBonus: 10,
  undealtPenaltyPoints: 50,
  seating: "RANDOM_START" as const,
};

const room = (names: string[]): RoomInfo => ({
  code: "ABCDE",
  version: names.length,
  state: "LOBBY",
  hostId: "p_0",
  capacity: 8,
  settings,
  players: names.map((name, i) => ({ playerId: `p_${i}`, name, host: i === 0, connected: false })),
});

vi.mock("next/link", () => ({
  default: ({ children, href }: { children: React.ReactNode; href: string }) => (
    <a href={href}>{children}</a>
  ),
}));

beforeEach(() => vi.useFakeTimers());
afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

async function show() {
  await act(async () => {
    render(<RoomPage code="ABCDE" />);
  });
}

describe("R-ROOM-01 room page", () => {
  it("R-ROOM-01 shows the code, who is at the table, the host and me", async () => {
    saveSession({ code: "ABCDE", playerId: "p_1", token: "t" });
    vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha", "Ravi Kumar"]));
    await show();

    expect(screen.getByTestId("room-code")).toHaveTextContent("ABCDE");
    const seats = screen.getByRole("list", { name: "Players" });
    expect(seats).toHaveTextContent("Asha");
    expect(seats).toHaveTextContent("Host");
    expect(seats).toHaveTextContent("Ravi Kumar");
    expect(seats).toHaveTextContent("You");
    expect(screen.getByText("2 of 8 at the table")).toBeInTheDocument();
    expect(screen.getByText(/seats drawn at the start/)).toBeInTheDocument();
    // Only the host has the Host badge, and only I have the You badge.
    const seatOf = (name: string) => screen.getByText(name).closest("li");
    expect(seatOf("Asha")).toHaveTextContent("Host");
    expect(seatOf("Asha")).not.toHaveTextContent("You");
    expect(seatOf("Ravi Kumar")).not.toHaveTextContent("Host");
    expect(seatOf("Ravi Kumar")).toHaveTextContent("You");
  });

  it("R-ROOM-03 shows a newcomer by itself every few seconds, without a reload", async () => {
    saveSession({ code: "ABCDE", playerId: "p_0", token: "t" });
    const get = vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha"]));
    await show();
    expect(screen.queryByText("Ravi")).not.toBeInTheDocument();

    get.mockResolvedValue(room(["Asha", "Ravi"]));
    await act(async () => {
      await vi.advanceTimersByTimeAsync(3000);
    });

    expect(screen.getByText("Ravi")).toBeInTheDocument();
    expect(screen.getByText("2 of 8 at the table")).toBeInTheDocument();
  });

  it("stops asking the server when the page is closed", async () => {
    const get = vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha"]));
    const page = render(<RoomPage code="ABCDE" />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(3000);
    });
    expect(get.mock.calls.length).toBeGreaterThan(1); // it really was asking
    page.unmount();
    const calls = get.mock.calls.length;

    await act(async () => {
      await vi.advanceTimersByTimeAsync(10000);
    });

    expect(get.mock.calls.length).toBe(calls);
  });

  it("R-ROOM-03 tells someone who never joined, and shows an error for a room that does not exist", async () => {
    vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha"]));
    await show();
    expect(screen.getByText(/not in this room yet/)).toBeInTheDocument();

    vi.restoreAllMocks();
    vi.spyOn(api, "getRoom").mockRejectedValue(new ApiError(404, "ROOM_NOT_FOUND", "x"));
    await show();
    expect(screen.getAllByRole("alert")[0]).toHaveTextContent("no room with that code");
  });
});
