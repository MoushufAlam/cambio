import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { room } from "@/test/fixtures";
import { PlayersTable } from "./PlayersTable";

describe("R-ROOM-10 the host removes a player", () => {
  it("R-ROOM-10 the host gets a two-click Remove on others but not on themselves", async () => {
    const onRemove = vi.fn();
    render(<PlayersTable room={room(["Asha", "Ravi"])} me="p_0" onRemove={onRemove} />);
    expect(screen.queryByRole("button", { name: "Remove Asha" })).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Remove Ravi" }));
    expect(onRemove).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Really remove Ravi" }));
    expect(onRemove).toHaveBeenCalledWith("p_1");
  });

  it("R-ROOM-10 a guest sees no Remove buttons", () => {
    render(<PlayersTable room={room(["Asha", "Ravi"])} me="p_1" />);
    expect(screen.queryByRole("button", { name: /Remove/ })).toBeNull();
  });
});
