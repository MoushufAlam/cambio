import { createSlice, type PayloadAction } from "@reduxjs/toolkit";

/** Small things about the page itself, such as a short message under a button. */
const uiSlice = createSlice({
  name: "ui",
  initialState: { notice: null as string | null },
  reducers: {
    noticeShown(state, action: PayloadAction<string>) {
      state.notice = action.payload;
    },
    noticeCleared(state) {
      state.notice = null;
    },
  },
});

export const { noticeShown, noticeCleared } = uiSlice.actions;
export default uiSlice.reducer;
