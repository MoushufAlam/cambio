import { act, fireEvent, render, screen } from "@testing-library/react";
import { Provider } from "react-redux";
import { afterEach, describe, expect, it, vi } from "vitest";
import { api } from "@/services/api";
import { makeStore } from "@/store";
import { sessionStarted } from "@/store/roomSlice";
import { connectRequested, EMOTE_MS } from "@/store/socketMiddleware";
import { fakeSocketFactory } from "@/test/fakeSocket";
import { room } from "@/test/fixtures";
import type { ChatEntry } from "@/types/chat";
import { ChatPanel } from "./ChatPanel";

function setup() {
  vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha", "Ravi"]));
  const fake = fakeSocketFactory();
  const store = makeStore({ socketFactory: fake.factory });
  store.dispatch(sessionStarted({ code: "ABCDE", playerId: "p_1", token: "tok" }));
  store.dispatch(connectRequested({ code: "ABCDE", token: "tok" }));
  render(
    <Provider store={store}>
      <ChatPanel me="p_1" />
    </Provider>,
  );
  return { store, socket: fake.last() };
}

const entry = (id: number, over: Partial<ChatEntry> = {}): ChatEntry => ({
  id,
  playerId: "p_2",
  name: "Ravi",
  text: `message ${id}`,
  emote: null,
  atEpochMs: 0,
  ...over,
});

const open = () => fireEvent.click(screen.getByRole("button", { name: /^Chat/ }));
const box = () => screen.getByRole("textbox", { name: "Message" }) as HTMLInputElement;
const type = (value: string) => fireEvent.change(box(), { target: { value } });

afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

describe("chat panel", () => {
  it("R-CHAT-04 shows markup as the characters typed, never as elements", () => {
    const { socket } = setup();
    open();
    const attack = '<img src=x onerror="alert(1)"><script>alert(2)</script><b>bold</b>';

    act(() => socket.callbacks.onChat(entry(1, { text: attack })));

    expect(screen.getByText(attack)).toBeTruthy();
    expect(document.querySelector("img, script, b img")).toBeNull();
  });

  it("R-CHAT-01 counts unread messages while closed, and none of my own", () => {
    const { socket } = setup();

    act(() => {
      socket.callbacks.onChat(entry(1));
      socket.callbacks.onChat(entry(2, { playerId: "p_1" }));
    });

    expect(screen.getByRole("button", { name: /Chat 1 unread/ })).toBeTruthy();
    open();
    expect(screen.getByText("message 2")).toBeTruthy();
  });

  it("R-CHAT-03 history and live messages do not double up, and stay in order", () => {
    const { store, socket } = setup();

    act(() => {
      socket.callbacks.onChat(entry(2));
      socket.callbacks.onChatHistory({ messages: [entry(1), entry(2)] });
    });

    expect(store.getState().chat.messages.map((m) => m.id)).toEqual([1, 2]);
  });

  it("R-CHAT-02 a refused message comes back into the box with the reason", () => {
    const { socket } = setup();
    open();
    type("too fast");
    fireEvent.click(screen.getByRole("button", { name: "Send" }));
    expect(socket.said).toEqual([{ text: "too fast" }]);
    expect(box().value).toBe("");

    act(() => socket.callbacks.onChatError({ commandId: "1", code: "RATE_LIMITED" }));

    expect(screen.getByRole("alert").textContent).toContain("Slow down");
    expect(box().value).toBe("too fast");
  });

  it("R-CHAT-02 will not send more than 200 characters, counting an emoji as one", () => {
    setup();
    open();
    const send = () => screen.getByRole("button", { name: "Send" }) as HTMLButtonElement;

    type("a".repeat(199) + "😀");
    expect(send().disabled).toBe(false);
    type("a".repeat(201));

    expect(send().disabled).toBe(true);
    expect(screen.getByText("Too long: 201 of 200.")).toBeTruthy();
  });

  it("R-CHAT-01 an emote floats for a moment and stays in the chat", () => {
    vi.useFakeTimers();
    const { store, socket } = setup();
    open();
    fireEvent.click(screen.getByRole("button", { name: "Send emote: On fire" }));
    expect(socket.said).toEqual([{ emote: "FIRE" }]);

    act(() => socket.callbacks.onChat(entry(1, { text: null, emote: "FIRE" })));
    expect(store.getState().chat.emotes.p_2?.emote).toBe("FIRE");
    act(() => void vi.advanceTimersByTime(EMOTE_MS));

    expect(store.getState().chat.emotes).toEqual({});
    expect(screen.getByRole("list", { name: "Messages" }).textContent).toContain("Ravi: 🔥");
  });
});
