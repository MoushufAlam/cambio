import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { ConnectionStatus } from "@/services/socket";

interface ConnectionState {
  status: ConnectionStatus | "idle";
  /** Why the server will not let this player into a room any more (a code, or REMOVED), and which room. */
  refusal: { room: string; reason: string } | null;
}

const initialState: ConnectionState = { status: "idle", refusal: null };

const connectionSlice = createSlice({
  name: "connection",
  initialState,
  reducers: {
    statusChanged(state, action: PayloadAction<ConnectionStatus>) {
      state.status = action.payload;
    },
    refused(state, action: PayloadAction<{ room: string; reason: string }>) {
      state.status = "refused";
      state.refusal = action.payload;
    },
    /** The socket was closed on purpose. A refusal stays, so the page can still explain it. */
    statusReset(state) {
      state.status = state.refusal ? "refused" : "idle";
    },
    /** A new connection starts from nothing. */
    connectionReset() {
      return initialState;
    },
  },
});

export const { statusChanged, refused, statusReset, connectionReset } = connectionSlice.actions;
export default connectionSlice.reducer;
