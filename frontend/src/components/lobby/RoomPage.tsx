"use client";

import Link from "next/link";
import { useEffect, useState, useSyncExternalStore } from "react";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { avatarColor, initials } from "@/lib/avatar";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { loadSession } from "@/services/session";
import type { PlayerInfo, RoomInfo } from "@/types/api";

const REFRESH_MS = 3000;

const SEATING_TEXT = {
  JOIN_ORDER: "seats in joining order",
  RANDOM_START: "seats drawn at the start",
  RANDOM_EACH_ROUND: "seats drawn every round",
} as const;

/**
 * The room before the game: the invite code and who is sitting at the table. It asks the server every
 * few seconds; step 2.5 replaces that with the live connection.
 */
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
    let stopped = false;
    const load = () =>
      api
        .getRoom(code)
        .then((info) => !stopped && (setRoom(info), setError("")))
        .catch((failure) => !stopped && setError(errorText(failure)));
    load();
    const timer = setInterval(load, REFRESH_MS);
    return () => {
      stopped = true;
      clearInterval(timer);
    };
  }, [code]);

  const seats = room ? room.capacity : 8;
  const players = room?.players ?? [];

  return (
    <main className="mx-auto flex min-h-screen max-w-4xl flex-col items-center gap-8 px-6 py-8">
      <Link href="/" className="text-3xl" aria-label="Cambio, back to the home page">
        <Logo />
      </Link>

      <section aria-label="Invite code" className="rise flex flex-col items-center gap-3">
        <p className="text-lg font-bold text-cream-200">Room code: share it with your friends</p>
        <div className="flex items-center gap-2" data-testid="room-code" aria-label={code}>
          {[...code].map((letter, i) => (
            <span
              key={i}
              aria-hidden="true"
              className="grid size-16 place-items-center rounded-xl bg-cream font-display text-5xl font-bold text-ink shadow-card sm:size-20 sm:text-6xl"
            >
              {letter}
            </span>
          ))}
        </div>
        <CopyButton text={code} />
      </section>

      {error && (
        <p role="alert" className="rounded-lg bg-ruby/20 px-4 py-2 font-semibold text-[#ffb4bc]">
          {error}
        </p>
      )}

      {room && (
        <section aria-label="Table" className="rise w-full" style={{ animationDelay: "0.1s" }}>
          <div className="mx-auto w-full max-w-3xl rounded-[50%/38%] border-[10px] border-[#6b4423] bg-felt-700 p-8 shadow-card sm:p-12">
            <p className="mb-5 text-center font-display text-2xl text-gold-300">
              {players.length} of {room.capacity} at the table
            </p>
            <ul aria-label="Players" className="flex flex-wrap items-start justify-center gap-4">
              {players.map((p) => (
                <Seat key={p.playerId} player={p} isMe={p.playerId === me} />
              ))}
              {Array.from({ length: Math.max(0, seats - players.length) }, (_, i) => (
                <li key={`empty-${i}`} aria-hidden="true" className="w-24">
                  <div className="mx-auto grid size-16 place-items-center rounded-full border-2 border-dashed border-cream/30 text-cream/30">
                    +
                  </div>
                </li>
              ))}
            </ul>
          </div>
          <p className="mt-6 text-center text-cream-200">
            {room.settings.rounds} {room.settings.rounds === 1 ? "round" : "rounds"} ·{" "}
            {room.settings.turnSeconds === 0
              ? "no turn timer"
              : `${room.settings.turnSeconds} s per turn`}{" "}
            · {SEATING_TEXT[room.settings.seating]}
          </p>
        </section>
      )}

      {!error && room && me === null && (
        <p className="text-cream-200">You are not in this room yet. Join it from the home page.</p>
      )}
      <p className="text-sm text-cream/60">Starting the game comes with the next step.</p>
    </main>
  );
}

function Seat({ player, isMe }: { player: PlayerInfo; isMe: boolean }) {
  return (
    <li className="flex w-24 flex-col items-center gap-1 text-center">
      <span
        aria-hidden="true"
        className="grid size-16 place-items-center rounded-full font-display text-2xl font-bold text-ink shadow-card ring-4 ring-cream/80"
        style={{ backgroundColor: avatarColor(player.playerId) }}
      >
        {initials(player.name)}
      </span>
      <span className="max-w-full truncate font-bold">{player.name}</span>
      <span className="flex gap-1 text-xs font-bold">
        {player.host && <span className="rounded-full bg-gold-400 px-2 py-0.5 text-ink">Host</span>}
        {isMe && <span className="rounded-full bg-cream px-2 py-0.5 text-ink">You</span>}
      </span>
    </li>
  );
}

function CopyButton({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);
  async function copy() {
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // Some browsers refuse; the code is on screen anyway.
    }
  }
  return (
    <Button look="secondary" onClick={copy} type="button" className="text-base">
      {copied ? "Copied!" : "Copy code"}
    </Button>
  );
}
