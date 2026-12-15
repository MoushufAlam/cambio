import { configureStore } from "@reduxjs/toolkit";
import roomReducer from "./roomSlice";

/** Redux DevTools stay off in production builds: they would show everything the page knows. */
export const devToolsEnabled = () => process.env.NODE_ENV !== "production";

export const makeStore = () =>
  configureStore({
    reducer: { room: roomReducer },
    devTools: devToolsEnabled(),
  });

export type AppStore = ReturnType<typeof makeStore>;
export type RootState = ReturnType<AppStore["getState"]>;
export type AppDispatch = AppStore["dispatch"];
