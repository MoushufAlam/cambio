import { vi } from "vitest";
import type { ChatSay } from "@/types/chat";
import type { CommandPayload, CommandType } from "@/types/game";
import type { RoomSocket, SocketCallbacks, SocketFactory } from "@/services/socket";

export interface FakeSocket extends RoomSocket {
  room: { code: string; token: string };
  callbacks: SocketCallbacks;
  sent: { type: CommandType; payload?: CommandPayload }[];
  said: ChatSay[];
  closed: boolean;
}

/** A socket factory for tests: nothing connects; the test plays the server by calling the callbacks. */
export function fakeSocketFactory() {
  const sockets: FakeSocket[] = [];
  const factory: SocketFactory = vi.fn((room, callbacks) => {
    const socket: FakeSocket = {
      room,
      callbacks,
      sent: [],
      said: [],
      say(message) {
        socket.said.push(message);
      },
      closed: false,
      send(type, payload) {
        socket.sent.push({ type, payload });
      },
      close() {
        socket.closed = true;
      },
    };
    sockets.push(socket);
    return socket;
  });
  return { factory, sockets, last: () => sockets[sockets.length - 1] };
}
