import { createAction, type Middleware } from "@reduxjs/toolkit";
import { api } from "@/services/api";
import { clearSession } from "@/services/session";
import type { RoomSocket, SocketFactory } from "@/services/socket";
import type { CommandPayload, CommandType } from "@/types/game";
import { connectionReset, refused, statusChanged, statusReset } from "./connectionSlice";
import { commandRefused, gameEventsReceived, viewReceived } from "./gameSlice";
import type { RootState } from "./rootReducer";
import { roomInfoReceived } from "./roomSlice";

export const connectRequested = createAction<{ code: string; token: string }>(
  "socket/connectRequested",
);
export const disconnectRequested = createAction("socket/disconnectRequested");
export const commandSent = createAction<{ type: CommandType; payload?: CommandPayload }>(
  "socket/commandSent",
);

/**
 * The only place that owns the socket (CLAUDE.md section 5). Components dispatch plain actions; messages
 * from the server come back as plain actions. The page re-reads the room after every (re)connect, so
 * nothing missed while offline stays missed.
 */
export function createSocketMiddleware(factory: SocketFactory): Middleware<object, RootState> {
  return (store) => {
    let socket: RoomSocket | null = null;
    // Counts connections, so a message from an old one is recognised and dropped.
    let generation = 0;

    const stop = () => {
      generation++;
      socket?.close();
      socket = null;
    };

    return (next) => (action) => {
      if (connectRequested.match(action)) {
        stop();
        store.dispatch(connectionReset());
        const { code, token } = action.payload;
        const mine = generation;
        const live =
          <A extends unknown[]>(handler: (...args: A) => void) =>
          (...args: A) => {
            if (mine === generation) handler(...args);
          };
        socket = factory(
          { code, token },
          {
            onStatus: live((status) => {
              store.dispatch(statusChanged(status));
              if (status === "connected") {
                api
                  .getRoom(code)
                  .then((info) => store.dispatch(roomInfoReceived(info)))
                  .catch(() => undefined);
              }
            }),
            onRoomEvent: live((event) => {
              store.dispatch(roomInfoReceived(event.room));
              const me = store.getState().room.session?.playerId;
              if (event.type === "PLAYER_LEFT" && event.playerId === me) {
                // The server removed me (I left in another tab, or the host removed me).
                clearSession(code);
                stop();
                store.dispatch(refused({ room: code, reason: "REMOVED" }));
              }
            }),
            onGameEvents: live((message) => store.dispatch(gameEventsReceived(message))),
            onView: live((message) => store.dispatch(viewReceived(message))),
            onCommandError: live((error) => store.dispatch(commandRefused(error))),
            onRefused: live((reason) => {
              clearSession(code);
              store.dispatch(refused({ room: code, reason }));
            }),
          },
        );
        return next(action);
      }
      if (disconnectRequested.match(action)) {
        stop();
        store.dispatch(statusReset());
        return next(action);
      }
      if (commandSent.match(action)) {
        socket?.send(action.payload.type, action.payload.payload);
        return next(action);
      }
      return next(action);
    };
  };
}
