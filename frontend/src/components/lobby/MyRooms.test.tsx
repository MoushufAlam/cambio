import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, api } from "@/services/api";
import { loadSession, saveSession } from "@/services/session";
import { room } from "@/test/fixtures";
import { MyRooms } from "./MyRooms";

beforeEach(() => vi.restoreAllMocks());

describe("R-ROOM-04 B-0006 the home page lists rooms I already have a seat in", () => {
  it("R-ROOM-04 shows a way back for each room that still exists, and forgets rooms that are gone", async () => {
    saveSession({ code: "AAAAA", playerId: "p_0", token: "t1" });
    saveSession({ code: "BBBBB", playerId: "p_1", token: "t2" });
    vi.spyOn(api, "getRoom").mockImplementation(async (code) => {
      if (code === "BBBBB") throw new ApiError(404, "ROOM_NOT_FOUND", "gone");
      return room(["Asha", "Ravi"], { code });
    });

    render(<MyRooms />);

    const link = await screen.findByRole("link", { name: "Back to room AAAAA" });
    expect(link).toHaveAttribute("href", "/room/AAAAA");
    await waitFor(() => expect(loadSession("BBBBB")).toBeNull());
    expect(screen.queryByRole("link", { name: "Back to room BBBBB" })).toBeNull();
  });

  it("R-ROOM-04 keeps a room in the list when the server just cannot be reached", async () => {
    saveSession({ code: "AAAAA", playerId: "p_0", token: "t1" });
    vi.spyOn(api, "getRoom").mockRejectedValue(new ApiError(0, "NETWORK", "offline"));

    render(<MyRooms />);

    expect(await screen.findByRole("link", { name: "Back to room AAAAA" })).toBeInTheDocument();
    expect(loadSession("AAAAA")).not.toBeNull();
  });

  it("shows nothing at all when I am in no room", async () => {
    const { container } = render(<MyRooms />);
    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });
});
