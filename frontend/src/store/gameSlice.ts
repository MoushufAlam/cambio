import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { CommandError, GameEvent, GameEventsMessage, GameViewMessage } from "@/types/game";

const KEEP_EVENTS = 60;

interface GameState {
  /** My own picture of the game. Only ever replaced by a newer one (D-021). */
  view: GameViewMessage | null;
  /** The latest public events, newest last, for the table log and animation. */
  events: GameEvent[];
  /** The last refusal of one of my commands. */
  lastError: CommandError | null;
  /** The server's clock minus this browser's clock when the view arrived, so countdowns are right on any clock. */
  clockOffsetMs: number;
}

const initialState: GameState = { view: null, events: [], lastError: null, clockOffsetMs: 0 };

const gameSlice = createSlice({
  name: "game",
  initialState,
  reducers: {
    viewReceived: {
      reducer(state, action: PayloadAction<GameViewMessage, string, { offsetMs: number }>) {
        if (state.view && action.payload.view.version < state.view.view.version) return;
        state.view = action.payload;
        state.clockOffsetMs = action.meta.offsetMs;
      },
      // The browser's clock is read here, outside the reducer, which must stay pure.
      prepare: (message: GameViewMessage) => ({
        payload: message,
        meta: { offsetMs: message.serverTimeEpochMs - Date.now() },
      }),
    },
    gameEventsReceived(state, action: PayloadAction<GameEventsMessage>) {
      state.events = [...state.events, ...action.payload.events].slice(-KEEP_EVENTS);
    },
    commandRefused(state, action: PayloadAction<CommandError>) {
      state.lastError = action.payload;
    },
    errorDismissed(state) {
      state.lastError = null;
    },
    /** R-POWER-10: a seen card is deleted from the store the moment its time is up. */
    revealsExpired(state, action: PayloadAction<number>) {
      if (!state.view) return;
      state.view.view.reveals = state.view.view.reveals.filter(
        (r) => r.expiresAtEpochMs > action.payload,
      );
    },
    /** R-PEEK-04: I looked away, so whatever I was seeing leaves the store at once. */
    revealsHidden(state) {
      if (state.view) state.view.view.reveals = [];
    },
    gameCleared() {
      return initialState;
    },
  },
});

export const {
  viewReceived,
  gameEventsReceived,
  commandRefused,
  errorDismissed,
  revealsExpired,
  revealsHidden,
  gameCleared,
} = gameSlice.actions;
export default gameSlice.reducer;
