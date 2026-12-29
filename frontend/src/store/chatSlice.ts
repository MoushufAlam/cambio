import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { ChatEntry, Emote } from "@/types/chat";
import { connectionReset } from "./connectionSlice";

/** As many as the server remembers (R-CHAT-03). */
const KEPT = 100;

interface ChatState {
  messages: ChatEntry[];
  /** The emote floating over each player right now. */
  emotes: Record<string, { id: number; emote: Emote }>;
  open: boolean;
  unread: number;
  draft: string;
  /** The text sent last, so a refusal can put it back into the box. */
  pending: string;
  error: string | null;
}

const initialState: ChatState = {
  messages: [],
  emotes: {},
  open: false,
  unread: 0,
  draft: "",
  pending: "",
  error: null,
};

/** Keeps them in the server's order and drops doubles: history and live messages can overlap. */
const merge = (known: ChatEntry[], more: ChatEntry[]) => {
  const byId = new Map([...known, ...more].map((m) => [m.id, m]));
  return [...byId.values()].sort((a, b) => a.id - b.id).slice(-KEPT);
};

const chatSlice = createSlice({
  name: "chat",
  initialState,
  reducers: {
    chatHistoryReceived(state, action: PayloadAction<ChatEntry[]>) {
      state.messages = merge(state.messages, action.payload);
    },
    chatReceived(state, action: PayloadAction<{ entry: ChatEntry; me: string | undefined }>) {
      const { entry, me } = action.payload;
      if (entry.playerId === me) state.error = null;
      state.messages = merge(state.messages, [entry]);
      // An emote floats over the seat, where everyone sees it, so it does not count as unread.
      if (entry.emote) state.emotes[entry.playerId] = { id: entry.id, emote: entry.emote };
      else if (!state.open && entry.playerId !== me) state.unread++;
    },
    /** Only the emote that started the timer is removed, not a newer one. */
    emoteExpired(state, action: PayloadAction<{ playerId: string; id: number }>) {
      const { playerId, id } = action.payload;
      if (state.emotes[playerId]?.id === id) delete state.emotes[playerId];
    },
    chatToggled(state) {
      state.open = !state.open;
      state.unread = 0;
    },
    draftChanged(state, action: PayloadAction<string>) {
      state.draft = action.payload;
      state.error = null;
    },
    textSubmitted(state) {
      state.pending = state.draft;
      state.draft = "";
      state.error = null;
    },
    chatRefused(state, action: PayloadAction<string>) {
      state.error = action.payload;
      if (!state.draft) state.draft = state.pending;
      state.pending = "";
    },
  },
  extraReducers: (builder) => {
    // A new room, or the same one opened again: nothing from before belongs to it.
    builder.addCase(connectionReset, () => initialState);
  },
});

export const {
  chatHistoryReceived,
  chatReceived,
  emoteExpired,
  chatToggled,
  draftChanged,
  textSubmitted,
  chatRefused,
} = chatSlice.actions;
export default chatSlice.reducer;
