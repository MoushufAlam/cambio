import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { Session } from "@/services/session";

interface RoomState {
  session: Session | null;
}

const initialState: RoomState = { session: null };

/** Who I am in the room I am in. The token lives here only while the page is open. */
const roomSlice = createSlice({
  name: "room",
  initialState,
  reducers: {
    sessionStarted(state, action: PayloadAction<Session>) {
      state.session = action.payload;
    },
    sessionEnded(state) {
      state.session = null;
    },
  },
});

export const { sessionStarted, sessionEnded } = roomSlice.actions;
export default roomSlice.reducer;
