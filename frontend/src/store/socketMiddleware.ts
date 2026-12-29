import { createAction, type Middleware } from "@reduxjs/toolkit";
import { api } from "@/services/api";
import { clearSession } from "@/services/session";
import type { RoomSocket, SocketFactory } from "@/services/socket";
import type { ChatSay } from "@/types/chat";
import type { CommandPayload, CommandType } from "@/types/game";
import {
  chatHistoryReceived,
  chatReceived,
  chatRefused,
  emoteExpired,
  textSubmitted,
} from "./chatSlice";
import { connectionReset, refused, statusChanged, statusReset } from "./connectionSlice";
import { commandRefused, gameEventsReceived, revealsHidden, viewReceived } from "./gameSlice";
import type { RootState } from "./rootReducer";
import { roomInfoReceived } from "./roomSlice";

export const connectRequested = createAction<{ code: string; token: string }>(
  "socket/connectRequested",
);
export const disconnectRequested = createAction("socket/disconnectRequested");
export const commandSent = createAction<{ type: CommandType; payload?: CommandPayload }>(
  "socket/commandSent",
);

export const chatSent = createAction<ChatSay>("socket/chatSent");

/** How long a quick emote floats over a seat. */
export const EMOTE_MS = 3000;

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
            onChat: live((entry) => {
              const me = store.getState().room.session?.playerId;
              store.dispatch(chatReceived({ entry, me }));
              if (entry.emote) {
                const { playerId, id } = entry;
                setTimeout(() => store.dispatch(emoteExpired({ playerId, id })), EMOTE_MS);
              }
            }),
            onChatHistory: live((history) => store.dispatch(chatHistoryReceived(history.messages))),
            onChatError: live((error) => store.dispatch(chatRefused(error.code))),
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
        if (action.payload.type === "SCREEN_LEFT") store.dispatch(revealsHidden());
        return next(action);
      }
      if (chatSent.match(action)) {
        socket?.say(action.payload);
        if ("text" in action.payload) store.dispatch(textSubmitted());
        return next(action);
      }
      return next(action);
    };
  };
}
