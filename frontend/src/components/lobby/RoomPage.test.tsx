import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Provider } from "react-redux";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, api } from "@/services/api";
import { loadSession, saveSession } from "@/services/session";
import { makeStore } from "@/store";
import { fakeSocketFactory } from "@/test/fakeSocket";
import { room } from "@/test/fixtures";
import type { RoomInfo } from "@/types/api";
import { RoomPage } from "./RoomPage";

const push = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));
vi.mock("next/link", () => ({
  default: ({ children, href }: { children: React.ReactNode; href: string }) => (
    <a href={href}>{children}</a>
  ),
}));

/** Players p_0 (the host) and p_1 are "Asha" and "Ravi". `me` is who this browser is. */
async function open(info: RoomInfo, me: "p_0" | "p_1" | null = "p_0") {
  const fake = fakeSocketFactory();
  const store = makeStore({ socketFactory: fake.factory });
  if (me) saveSession({ code: "ABCDE", playerId: me, token: `token-of-${me}` });
  vi.spyOn(api, "getRoom").mockResolvedValue(info);
  await act(async () => {
    render(
      <Provider store={store}>
        <RoomPage code="ABCDE" />
      </Provider>,
    );
  });
  return { ...fake, store };
}

const seatOf = (name: string) => screen.getByText(name).closest("li")!;

beforeEach(() => {
  push.mockClear();
  vi.restoreAllMocks();
});

describe("lobby: joining and connecting", () => {
  it("R-ROOM-03 opening an invite link without a seat asks for a name, then joins and goes live", async () => {
    const join = vi
      .spyOn(api, "joinRoom")
      .mockResolvedValue({ code: "ABCDE", playerId: "p_1", token: "tok-new" });
    const { sockets } = await open(room(["Asha", "Ravi"]), null);
    expect(screen.getByRole("form", { name: "Join this room" })).toBeInTheDocument();
    expect(sockets).toHaveLength(0);

    await userEvent.type(screen.getByLabelText("Your name"), "Ravi");
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));

    await waitFor(() => expect(sockets).toHaveLength(1));
    expect(join).toHaveBeenCalledWith("ABCDE", "Ravi");
    expect(sockets[0].room).toEqual({ code: "ABCDE", token: "tok-new" });
    expect(loadSession("ABCDE")?.playerId).toBe("p_1");
  });

  it("R-ROOM-03 a wrong or full invite shows a clear message and does not connect", async () => {
    vi.spyOn(api, "joinRoom").mockRejectedValue(new ApiError(409, "ROOM_FULL", "x"));
    const { sockets } = await open(room(["Asha"]), null);

    await userEvent.type(screen.getByLabelText("Your name"), "Ravi");
    await userEvent.click(screen.getByRole("button", { name: "Join room" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("full");
    expect(sockets).toHaveLength(0);
  });

  it("R-ROOM-04 with a saved seat it connects with my token and shows when it is live", async () => {
    const { sockets, last } = await open(room(["Asha", "Ravi"]), "p_1");

    expect(sockets).toHaveLength(1);
    expect(last().room).toEqual({ code: "ABCDE", token: "token-of-p_1" });
    await act(async () => last().callbacks.onStatus("connecting"));
    expect(screen.getByRole("status")).toHaveTextContent("Connecting");
    await act(async () => last().callbacks.onStatus("connected"));
    expect(screen.getByRole("status")).toHaveTextContent("Live");
    await act(async () => last().callbacks.onStatus("reconnecting"));
    expect(screen.getByRole("status")).toHaveTextContent("Reconnecting");
  });

  it("closes the socket when the page is left", async () => {
    const fake = await open(room(["Asha"]));
    const socket = fake.last();
    const { unmount } = render(<div />);
    unmount();
    await act(async () => fake.store.dispatch({ type: "socket/disconnectRequested" }));

    expect(socket.closed).toBe(true);
  });

  it("R-ROOM-05 if the server removed me or the room is gone, the page says so and offers the way home", async () => {
    const { last } = await open(room(["Asha", "Ravi"]), "p_1");

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "PLAYER_LEFT",
        playerId: "p_1",
        room: room(["Asha"], { version: 9 }),
      }),
    );

    expect(screen.getByRole("alert")).toHaveTextContent("no longer in this room");
    expect(screen.getByRole("link", { name: "Back to the home page" })).toHaveAttribute(
      "href",
      "/",
    );
    expect(loadSession("ABCDE")).toBeNull();
  });

  it("shows the reason for each final refusal", async () => {
    const { last } = await open(room(["Asha"]));

    await act(async () => last().callbacks.onRefused("ROOM_NOT_FOUND"));

    expect(screen.getByRole("alert")).toHaveTextContent("does not exist any more");
  });
});

describe("lobby: who is at the table", () => {
  it("R-ROOM-01 shows the invite code, who is here, who is the host, who I am, and who is online", async () => {
    await open(room(["Asha", "Ravi Kumar"], { online: [0] }), "p_1");

    expect(screen.getByTestId("room-code")).toHaveTextContent("ABCDE");
    expect(screen.getByText("2 of 8 at the table")).toBeInTheDocument();
    expect(seatOf("Asha")).toHaveTextContent("Host");
    expect(seatOf("Asha")).not.toHaveTextContent("You");
    expect(seatOf("Asha")).toHaveTextContent("Online");
    expect(seatOf("Ravi Kumar")).not.toHaveTextContent("Host");
    expect(seatOf("Ravi Kumar")).toHaveTextContent("You");
    expect(seatOf("Ravi Kumar")).toHaveTextContent("Offline");
  });

  it("R-ROOM-03 shows a newcomer, a disconnect and a reconnect the moment they happen, without any reload", async () => {
    const { last } = await open(room(["Asha"], { online: [0] }));
    expect(screen.queryByText("Ravi")).not.toBeInTheDocument();

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "PLAYER_JOINED",
        playerId: "p_1",
        room: room(["Asha", "Ravi"], { version: 2, online: [0, 1] }),
      }),
    );
    expect(seatOf("Ravi")).toHaveTextContent("Online");
    expect(screen.getByText("2 of 8 at the table")).toBeInTheDocument();

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "PLAYER_DISCONNECTED",
        playerId: "p_1",
        room: room(["Asha", "Ravi"], { version: 3, online: [0] }),
      }),
    );
    expect(seatOf("Ravi")).toHaveTextContent("Offline");

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "PLAYER_CONNECTED",
        playerId: "p_1",
        room: room(["Asha", "Ravi"], { version: 4, online: [0, 1] }),
      }),
    );
    expect(seatOf("Ravi")).toHaveTextContent("Online");
  });

  it("R-ROOM-05 when the host leaves, the new host's badge moves to them", async () => {
    const { last } = await open(room(["Asha", "Ravi"]), "p_1");

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "HOST_CHANGED",
        playerId: "p_1",
        room: room(["Ravi"], { version: 5, hostId: "p_1" }),
      }),
    );

    expect(screen.queryByText("Asha")).not.toBeInTheDocument();
    expect(seatOf("Ravi")).toHaveTextContent("Host");
    expect(screen.getByRole("button", { name: "Start game" })).toBeInTheDocument();
  });

  it("copies the room code and an invite link that opens straight into this room", async () => {
    await open(room(["Asha"]));
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, "clipboard", { value: { writeText }, configurable: true });

    await userEvent.click(screen.getByRole("button", { name: "Copy code" }));
    expect(writeText).toHaveBeenLastCalledWith("ABCDE");
    expect(await screen.findByRole("button", { name: "Code copied!" })).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Copy invite link" }));
    expect(writeText).toHaveBeenLastCalledWith(`${window.location.origin}/room/ABCDE`);
  });

  it("R-ROOM-05 leaving tells the server, forgets my seat and goes home", async () => {
    const leave = vi.spyOn(api, "leaveRoom").mockResolvedValue(undefined);
    await open(room(["Asha", "Ravi"]), "p_1");

    await userEvent.click(screen.getByRole("button", { name: "Leave room" }));

    expect(leave).toHaveBeenCalledWith("ABCDE", "token-of-p_1");
    expect(loadSession("ABCDE")).toBeNull();
    expect(push).toHaveBeenCalledWith("/");
  });
});

describe("lobby: starting the game", () => {
  it("R-ROOM-01 the host cannot start alone: the button is off and says why", async () => {
    await open(room(["Asha"]));

    expect(screen.getByRole("button", { name: "Start game" })).toBeDisabled();
    expect(screen.getByText("Waiting for at least 2 players.")).toBeInTheDocument();
  });

  it("R-ROOM-01 with two players the host can start, and the command goes to the server", async () => {
    const { last } = await open(room(["Asha", "Ravi"]));
    const start = screen.getByRole("button", { name: "Start game" });
    expect(start).toBeEnabled();

    await userEvent.click(start);

    expect(last().sent).toEqual([{ type: "START_GAME", payload: undefined }]);
  });

  it("R-ROOM-09 only the host sees Start; everyone else waits and sees the rules read-only", async () => {
    await open(room(["Asha", "Ravi"]), "p_1");

    expect(screen.queryByRole("button", { name: "Start game" })).not.toBeInTheDocument();
    expect(screen.getByText(/Waiting for the host/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Save settings" })).not.toBeInTheDocument();
    const rules = screen.getByRole("region", { name: "Game settings" });
    expect(within(rules).getByText("Rounds").nextSibling).toHaveTextContent("3");
    expect(within(rules).getByText("Turn timer").nextSibling).toHaveTextContent("60 s");
    expect(within(rules).getByText("Seating").nextSibling).toHaveTextContent(
      "Drawn by lot when the game starts",
    );
  });

  it("shows a plain message when the server refuses, and lets me dismiss it", async () => {
    const { last } = await open(room(["Asha", "Ravi"]));

    await act(async () =>
      last().callbacks.onCommandError({ commandId: "c1", code: "NOT_ENOUGH_PLAYERS" }),
    );
    expect(screen.getByRole("alert")).toHaveTextContent("At least 2 players are needed");

    await userEvent.click(screen.getByRole("button", { name: "Dismiss" }));
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("R-ROOM-04 once the game has started the lobby says so, hides Start, and locks the settings", async () => {
    await open(room(["Asha", "Ravi"], { state: "PLAYING" }));

    expect(screen.getByText(/The game has started/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Start game" })).not.toBeInTheDocument();
    expect(screen.getByLabelText("Number of rounds")).toBeDisabled();
    expect(screen.getByText(/locked while a round is being played/)).toBeInTheDocument();
  });
});

describe("lobby: the host's settings", () => {
  it("R-ROOM-09 the host starts with the saved rules, can save only after a change, and the server gets all of them", async () => {
    const update = vi.spyOn(api, "updateSettings").mockResolvedValue(room(["Asha", "Ravi"]));
    await open(room(["Asha", "Ravi"]));
    const save = screen.getByRole("button", { name: "Save settings" });
    expect(screen.getByLabelText("Number of rounds")).toHaveValue(3);
    expect(save).toBeDisabled();

    await userEvent.clear(screen.getByLabelText("Number of rounds"));
    await userEvent.type(screen.getByLabelText("Number of rounds"), "5");
    await userEvent.selectOptions(screen.getByLabelText("Seating"), "Drawn again every round");
    expect(save).toBeEnabled();
    await userEvent.click(save);

    expect(update).toHaveBeenCalledWith(
      "ABCDE",
      "token-of-p_0",
      expect.objectContaining({
        rounds: 5,
        seating: "RANDOM_EACH_ROUND",
        turnSeconds: 60,
        wrongCambioPenalty: 20,
      }),
    );
  });

  it("R-ROOM-09 the form shows the new rules after the server announces them", async () => {
    const { last } = await open(room(["Asha", "Ravi"]));

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "SETTINGS_CHANGED",
        playerId: "p_0",
        room: room(["Asha", "Ravi"], { version: 6, settings: { ...room([]).settings, rounds: 7 } }),
      }),
    );

    expect(screen.getByLabelText("Number of rounds")).toHaveValue(7);
    expect(screen.getByRole("button", { name: "Save settings" })).toBeDisabled();
  });

  it("R-ROOM-09 a guest sees the host's new rules the moment they change", async () => {
    const { last } = await open(room(["Asha", "Ravi"]), "p_1");

    await act(async () =>
      last().callbacks.onRoomEvent({
        type: "SETTINGS_CHANGED",
        playerId: "p_0",
        room: room(["Asha", "Ravi"], {
          version: 6,
          settings: { ...room([]).settings, rounds: 9, turnSeconds: 0 },
        }),
      }),
    );

    const rules = screen.getByRole("region", { name: "Game settings" });
    expect(within(rules).getByText("Rounds").nextSibling).toHaveTextContent("9");
    expect(within(rules).getByText("Turn timer").nextSibling).toHaveTextContent("Off");
  });

  it("R-ROOM-09 shows the server's refusal of a setting and keeps the form", async () => {
    vi.spyOn(api, "updateSettings").mockRejectedValue(
      new ApiError(400, "INVALID_SETTINGS", "peekSeconds must be 3 to 15"),
    );
    await open(room(["Asha", "Ravi"]));

    await userEvent.clear(screen.getByLabelText("Start peek, seconds (3 to 15)"));
    await userEvent.type(screen.getByLabelText("Start peek, seconds (3 to 15)"), "9");
    await userEvent.click(screen.getByRole("button", { name: "Save settings" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("peekSeconds must be 3 to 15");
    expect(screen.getByLabelText("Start peek, seconds (3 to 15)")).toHaveValue(9);
  });
});
