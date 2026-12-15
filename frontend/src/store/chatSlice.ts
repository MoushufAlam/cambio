import { createSlice } from "@reduxjs/toolkit";

/** Placeholder: chat arrives in step 4.1. */
const chatSlice = createSlice({
  name: "chat",
  initialState: { messages: [] as { id: string; from: string; text: string }[] },
  reducers: {},
});

export default chatSlice.reducer;
