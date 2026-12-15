import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { Session } from "@/services/session";
import type { RoomInfo } from "@/types/api";

interface RoomState {
  session: Session | null;
  /** The public lobby. Only ever replaced by something newer (D-021). */
  info: RoomInfo | null;
}

const initialState: RoomState = { session: null, info: null };

/** Who I am in the room, and what the room looks like. The token lives here only while the page is open. */
const roomSlice = createSlice({
  name: "room",
  initialState,
  reducers: {
    sessionStarted(state, action: PayloadAction<Session>) {
      state.session = action.payload;
    },
    sessionEnded() {
      return initialState;
    },
    roomInfoReceived(state, action: PayloadAction<RoomInfo>) {
      const current = state.info;
      if (
        current &&
        current.code === action.payload.code &&
        action.payload.version < current.version
      )
        return;
      state.info = action.payload;
    },
  },
});

export const { sessionStarted, sessionEnded, roomInfoReceived } = roomSlice.actions;
export default roomSlice.reducer;
