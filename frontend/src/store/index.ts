import { configureStore } from "@reduxjs/toolkit";
import { createRoomSocket, type SocketFactory } from "@/services/socket";
import { rootReducer } from "./rootReducer";
import { revealSweeper } from "./revealSweeper";
import { createSocketMiddleware } from "./socketMiddleware";

export type { RootState } from "./rootReducer";

/** Redux DevTools stay off in production builds: they would show everything the page knows. */
export const devToolsEnabled = () => process.env.NODE_ENV !== "production";

/** The socket factory can be replaced, so tests never open a real connection. */
export const makeStore = (options: { socketFactory?: SocketFactory } = {}) =>
  configureStore({
    reducer: rootReducer,
    middleware: (getDefault) =>
      getDefault().concat(
        createSocketMiddleware(options.socketFactory ?? createRoomSocket),
        revealSweeper,
      ),
    devTools: devToolsEnabled(),
  });

export type AppStore = ReturnType<typeof makeStore>;
export type AppDispatch = AppStore["dispatch"];
