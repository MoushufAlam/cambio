import { combineReducers } from "@reduxjs/toolkit";
import chatReducer from "./chatSlice";
import connectionReducer from "./connectionSlice";
import gameReducer from "./gameSlice";
import roomReducer from "./roomSlice";
import uiReducer from "./uiSlice";

export const rootReducer = combineReducers({
  connection: connectionReducer,
  room: roomReducer,
  game: gameReducer,
  chat: chatReducer,
  ui: uiReducer,
});

export type RootState = ReturnType<typeof rootReducer>;
