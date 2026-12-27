import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { room } from "@/test/fixtures";
import { PlayersTable } from "./PlayersTable";

describe("R-ROOM-11 the host hands the host role to another player", () => {
  it("R-ROOM-11 the host gets a two-click Make host on others, never on themselves", async () => {
    const onMakeHost = vi.fn();
    render(<PlayersTable room={room(["Asha", "Ravi"])} me="p_0" onMakeHost={onMakeHost} />);
    expect(screen.queryByRole("button", { name: "Make Asha host" })).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Make Ravi host" }));
    expect(onMakeHost).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Really make Ravi host" }));
    expect(onMakeHost).toHaveBeenCalledWith("p_1");
  });

  it("R-ROOM-11 a guest sees no Make host buttons", () => {
    render(<PlayersTable room={room(["Asha", "Ravi"])} me="p_1" />);
    expect(screen.queryByRole("button", { name: /Make .* host/ })).toBeNull();
  });
});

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
