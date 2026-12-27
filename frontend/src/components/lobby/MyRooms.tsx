"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Panel } from "@/components/common/Panel";
import { ApiError, api } from "@/services/api";
import { clearSession, listSessions, type Session } from "@/services/session";

/**
 * Rooms this browser already has a seat in, so closing the tab (or the whole browser) is never the end of
 * a game: one click goes back to the same seat (R-ROOM-04, B-0006). A room the server no longer knows is forgotten.
 */
export function MyRooms() {
  const [rooms, setRooms] = useState<Session[]>([]);

  useEffect(() => {
    let alive = true;
    Promise.all(
      listSessions().map(async (session) => {
        try {
          await api.getRoom(session.code);
          return session;
        } catch (failure) {
          // Only a room that is really gone is forgotten; a failed connection says nothing about it.
          if (failure instanceof ApiError && failure.code === "ROOM_NOT_FOUND") {
            clearSession(session.code);
            return null;
          }
          return session;
        }
      }),
    ).then((found) => {
      if (alive) setRooms(found.filter((s): s is Session => s !== null));
    });
    return () => {
      alive = false;
    };
  }, []);

  if (rooms.length === 0) return null;
  return (
    <Panel title="Your rooms">
      <ul className="flex flex-col gap-2">
        {rooms.map((session) => (
          <li key={session.code}>
            <Link
              href={`/room/${session.code}`}
              aria-label={`Back to room ${session.code}`}
              className="flex items-center justify-between rounded-xl bg-gold-400 px-4 py-3 font-display text-lg font-semibold text-ink shadow-chunky hover:bg-gold-300"
            >
              <span>Back to your room</span>
              <span className="font-mono tracking-[0.3em]">{session.code}</span>
            </Link>
          </li>
        ))}
      </ul>
    </Panel>
  );
}
