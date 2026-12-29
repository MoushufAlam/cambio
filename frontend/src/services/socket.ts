import { Client, ReconnectionTimeMode, type IMessage } from "@stomp/stompjs";
import { socketUrl } from "./endpoint";
import type {
  CommandError,
  CommandPayload,
  CommandType,
  GameEventsMessage,
  GameViewMessage,
  RoomEvent,
} from "@/types/game";
import type { ChatEntry, ChatError, ChatHistory, ChatSay } from "@/types/chat";

export type ConnectionStatus = "connecting" | "connected" | "reconnecting" | "refused";

/** What the socket tells the rest of the app. The socket never touches the store or the page itself. */
export interface SocketCallbacks {
  onStatus(status: ConnectionStatus): void;
  onRoomEvent(event: RoomEvent): void;
  onGameEvents(message: GameEventsMessage): void;
  onView(message: GameViewMessage): void;
  onCommandError(error: CommandError): void;
  onChat(entry: ChatEntry): void;
  onChatHistory(history: ChatHistory): void;
  onChatError(error: ChatError): void;
  /** The server refused this player for good (bad token, room gone): do not retry. */
  onRefused(code: string): void;
}

export interface RoomSocket {
  send(type: CommandType, payload?: CommandPayload): void;
  say(message: ChatSay): void;
  close(): void;
}

export type SocketFactory = (
  room: { code: string; token: string },
  callbacks: SocketCallbacks,
) => RoomSocket;

// A refusal that will not go away by trying again.
const FINAL_REFUSALS = new Set(["INVALID_TOKEN", "ROOM_NOT_FOUND", "NOT_ALLOWED"]);

const newId = () => `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 10)}`;

/**
 * One STOMP connection to a room (D-020, D-042): the room and token go in the CONNECT headers, never in
 * the URL. It reconnects by itself, starting after 1 second and waiting longer each time up to 15 seconds.
 */
export const createRoomSocket: SocketFactory = ({ code, token }, rawCallbacks) => {
  // Once closed, a socket must stay silent: its late "closed" message would otherwise overwrite the
  // status of the connection that replaced it.
  let closed = false;
  const callbacks: SocketCallbacks = {
    onStatus: (status) => !closed && rawCallbacks.onStatus(status),
    onRoomEvent: (event) => !closed && rawCallbacks.onRoomEvent(event),
    onGameEvents: (message) => !closed && rawCallbacks.onGameEvents(message),
    onView: (message) => !closed && rawCallbacks.onView(message),
    onCommandError: (error) => !closed && rawCallbacks.onCommandError(error),
    onRefused: (reason) => !closed && rawCallbacks.onRefused(reason),
    onChat: (entry) => !closed && rawCallbacks.onChat(entry),
    onChatHistory: (history) => !closed && rawCallbacks.onChatHistory(history),
    onChatError: (error) => !closed && rawCallbacks.onChatError(error),
  };

  const client = new Client({
    brokerURL: socketUrl(),
    connectHeaders: { room: code, token },
    reconnectDelay: 1000,
    maxReconnectDelay: 15000,
    reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
  });

  const parse = <T>(message: IMessage): T | null => {
    try {
      return JSON.parse(message.body) as T;
    } catch {
      return null;
    }
  };

  client.onConnect = () => {
    callbacks.onStatus("connected");
    // Subscribing here means every reconnect subscribes again.
    client.subscribe(`/topic/room/${code}/events`, (message) => {
      const body = parse<RoomEvent | GameEventsMessage>(message);
      if (!body) return;
      if (body.type === "GAME_EVENTS") callbacks.onGameEvents(body as GameEventsMessage);
      else callbacks.onRoomEvent(body as RoomEvent);
    });
    client.subscribe("/user/queue/view", (message) => {
      const view = parse<GameViewMessage>(message);
      if (view) callbacks.onView(view);
    });
    client.subscribe("/user/queue/errors", (message) => {
      const error = parse<CommandError>(message);
      if (error) callbacks.onCommandError(error);
    });
    // Answers once with the current picture of a running game (a reconnect lands in the middle of it).
    client.subscribe(`/app/room/${code}/view`, (message) => {
      const view = parse<GameViewMessage>(message);
      if (view) callbacks.onView(view);
    });
    client.subscribe(`/topic/room/${code}/chat`, (message) => {
      const entry = parse<ChatEntry>(message);
      if (entry) callbacks.onChat(entry);
    });
    client.subscribe("/user/queue/chat-errors", (message) => {
      const error = parse<ChatError>(message);
      if (error) callbacks.onChatError(error);
    });
    // Answers once with what was said before (R-CHAT-03).
    client.subscribe(`/app/room/${code}/chat`, (message) => {
      const history = parse<ChatHistory>(message);
      if (history) callbacks.onChatHistory(history);
    });
  };

  client.onStompError = (frame) => {
    const reason = frame.headers["message"] ?? "";
    if (FINAL_REFUSALS.has(reason)) {
      callbacks.onStatus("refused");
      callbacks.onRefused(reason);
      closed = true;
      void client.deactivate();
    }
  };

  client.onWebSocketClose = () => {
    callbacks.onStatus(client.active ? "reconnecting" : "refused");
  };

  callbacks.onStatus("connecting");
  client.activate();

  return {
    send(type, payload) {
      if (!client.connected) return;
      client.publish({
        destination: `/app/room/${code}/command`,
        body: JSON.stringify({ commandId: newId(), type, payload: payload ?? null }),
      });
    },
    say(message) {
      if (!client.connected) return;
      client.publish({
        destination: `/app/room/${code}/chat`,
        body: JSON.stringify({ commandId: newId(), ...message }),
      });
    },
    close() {
      closed = true;
      void client.deactivate();
    },
  };
};
