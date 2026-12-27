import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Provider } from "react-redux";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, api } from "@/services/api";
import { loadSession, saveSession } from "@/services/session";
import { makeStore } from "@/store";
import { CreateRoomForm } from "./CreateRoomForm";
import { JoinRoomForm } from "./JoinRoomForm";

const push = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

function renderWithStore(ui: React.ReactElement) {
  const store = makeStore();
  render(<Provider store={store}>{ui}</Provider>);
  return store;
}

beforeEach(() => {
  push.mockClear();
  vi.restoreAllMocks();
});

describe("R-ROOM-01 create form", () => {
  it("R-ROOM-01 sends the name and settings, remembers my session and opens the room page", async () => {
    const create = vi
      .spyOn(api, "createRoom")
      .mockResolvedValue({ code: "ABCDE", playerId: "p_1", token: "tok" });
    const store = renderWithStore(<CreateRoomForm />);

    await userEvent.type(screen.getByLabelText("Your name"), "Asha");
    await userEvent.clear(screen.getByLabelText("Number of rounds"));
    await userEvent.type(screen.getByLabelText("Number of rounds"), "5");
    await userEvent.click(screen.getByRole("button", { name: "Create room" }));

    await waitFor(() => expect(push).toHaveBeenCalledWith("/room/ABCDE"));
    expect(create).toHaveBeenCalledWith(
      "Asha",
      expect.objectContaining({
        rounds: 5,
        minCircles: 1,
        turnSeconds: 60,
        seating: "RANDOM_START",
      }),
    );
    expect(store.getState().room.session).toEqual({ code: "ABCDE", playerId: "p_1", token: "tok" });
    expect(loadSession("ABCDE")?.token).toBe("tok");
  });

  it("R-SETUP-07 the host can pick how seats are drawn, and random at the start is the default", async () => {
    const create = vi
      .spyOn(api, "createRoom")
      .mockResolvedValue({ code: "ABCDE", playerId: "p_1", token: "t" });
    renderWithStore(<CreateRoomForm />);
    expect(screen.getByLabelText("Seating")).toHaveValue("RANDOM_START");

    await userEvent.type(screen.getByLabelText("Your name"), "Asha");
    await userEvent.selectOptions(screen.getByLabelText("Seating"), "Drawn again every round");
    await userEvent.click(screen.getByRole("button", { name: "Create room" }));

    await waitFor(() => expect(create).toHaveBeenCalled());
    expect(create).toHaveBeenCalledWith(
      "Asha",
      expect.objectContaining({ seating: "RANDOM_EACH_ROUND" }),
    );
  });

  it("R-ROOM-01 shows the server's refusal and stays on the page", async () => {
    vi.spyOn(api, "createRoom").mockRejectedValue(
      new ApiError(400, "INVALID_SETTINGS", "peekSeconds must be 3 to 15"),
    );
    renderWithStore(<CreateRoomForm />);

    await userEvent.type(screen.getByLabelText("Your name"), "Asha");
    await userEvent.click(screen.getByRole("button", { name: "Create room" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("peekSeconds must be 3 to 15");
    expect(push).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Create room" })).toBeEnabled();
  });
});

describe("R-ROOM-03 join form", () => {
  it("R-ROOM-04 B-0006 typing the code of a room I already have a seat in takes me back, even if the room is locked", async () => {
    saveSession({ code: "ABCDE", playerId: "p_0", token: "mine" });
    const join = vi
      .spyOn(api, "joinRoom")
      .mockRejectedValue(new ApiError(409, "ROOM_LOCKED", "locked"));
    renderWithStore(<JoinRoomForm />);

    await userEvent.type(screen.getByLabelText("Room code"), "abcde");
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));

    await waitFor(() => expect(push).toHaveBeenCalledWith("/room/ABCDE"));
    expect(join).not.toHaveBeenCalled();
    expect(screen.queryByRole("alert")).toBeNull();
  });

  it("R-ROOM-03 sends the code in capitals and the name, then opens the room page", async () => {
    const join = vi
      .spyOn(api, "joinRoom")
      .mockResolvedValue({ code: "ABCDE", playerId: "p_2", token: "t2" });
    renderWithStore(<JoinRoomForm />);

    await userEvent.type(screen.getByLabelText("Your name"), "Ravi");
    await userEvent.type(screen.getByLabelText("Room code"), " abcde");
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));

    await waitFor(() => expect(push).toHaveBeenCalledWith("/room/ABCDE"));
    expect(join).toHaveBeenCalledWith("ABCDE", "Ravi");
  });

  it("R-ROOM-03 says clearly when the room does not exist or is full", async () => {
    const join = vi.spyOn(api, "joinRoom");
    renderWithStore(<JoinRoomForm />);
    await userEvent.type(screen.getByLabelText("Your name"), "Ravi");
    await userEvent.type(screen.getByLabelText("Room code"), "ZZZZZ");

    join.mockRejectedValueOnce(new ApiError(404, "ROOM_NOT_FOUND", "x"));
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("no room with that code");

    join.mockRejectedValueOnce(new ApiError(409, "ROOM_FULL", "x"));
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));
    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("full"));
    expect(push).not.toHaveBeenCalled();
  });
});
