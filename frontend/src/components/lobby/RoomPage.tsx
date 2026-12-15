"use client";

import Link from "next/link";
import { useEffect, useState, useSyncExternalStore } from "react";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { loadSession } from "@/services/session";
import type { RoomInfo } from "@/types/api";

/** A plain room page: the code and who is in. The live lobby comes in step 2.5. */
export function RoomPage({ code }: { code: string }) {
  const [room, setRoom] = useState<RoomInfo | null>(null);
  const [error, setError] = useState("");
  // Nothing changes the stored session while this page is open, so there is nothing to subscribe to.
  const me = useSyncExternalStore(
    () => () => {},
    () => loadSession(code)?.playerId ?? null,
    () => null,
  );

  useEffect(() => {
    api
      .getRoom(code)
      .then(setRoom)
      .catch((failure) => setError(errorText(failure)));
  }, [code]);

  return (
    <main className="mx-auto flex max-w-xl flex-col gap-4 p-8">
      <h1 className="text-3xl font-bold">
        Room{" "}
        <span data-testid="room-code" className="font-mono">
          {code}
        </span>
      </h1>
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      {room && (
        <ul aria-label="Players">
          {room.players.map((p) => (
            <li key={p.playerId}>
              {p.name}
              {p.host && " (host)"}
              {p.playerId === me && " (you)"}
            </li>
          ))}
        </ul>
      )}
      {!error && me === null && <p>You are not in this room yet. Join it from the home page.</p>}
      <p className="text-gray-600">The live lobby arrives in the next step.</p>
      <Link className="underline" href="/">
        Back to the home page
      </Link>
    </main>
  );
}
