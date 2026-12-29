"use client";

import { useEffect, useRef, useState, type ReactNode } from "react";
import { avatarColor, initials } from "@/lib/avatar";
import { playCues } from "@/sound/synth";
import type { PlayerView } from "@/types/game";

/** How long the table sees who ended the round before the leaderboard comes in. */
export const ANNOUNCE_MS = 3000;

/**
 * The results over the table when a round or the game ends. First it says who called Cambio (or ran out of
 * cards), then the leaderboard comes in with its tune (R-CAMBIO-06).
 */
export function ResultsScreen({
  view,
  names,
  fixed,
  announce = false,
  onClose,
  children,
}: {
  view: PlayerView;
  names: Record<string, string>;
  /** Cover the whole window (the waiting room), not just this table. */
  fixed?: boolean;
  /** The round ended just now, in front of this player: announce it first and play the tune. */
  announce?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  // Fixed when the screen appears: later messages must not restart or skip the wait.
  const [fresh] = useState(announce);
  const [shown, setShown] = useState(!announce);
  const played = useRef(false);
  const winners = view.standings
    ?.filter((s) => s.winner)
    .map((s) => names[s.playerId] ?? s.playerId);
  const emptied = view.lastRound?.cause === "EMPTY_HAND";
  const callerId = view.lastRound?.callerId ?? "";
  const caller = names[callerId] ?? callerId;
  const over = Boolean(winners);

  useEffect(() => {
    if (shown) return;
    const timer = setTimeout(() => setShown(true), ANNOUNCE_MS);
    return () => clearTimeout(timer);
  }, [shown]);

  useEffect(() => {
    if (!shown || !fresh || played.current) return;
    played.current = true;
    playCues([{ name: over ? "win" : "round", wait: 0 }]);
  }, [shown, fresh, over]);

  return (
    <div
      role="dialog"
      aria-label="Round results"
      className={`${fixed ? "fixed" : "absolute"} inset-0 z-[60] overflow-auto rounded-3xl p-3 ${shown ? "results-backdrop" : "announce-backdrop"}`}
    >
      {winners && shown && (
        <div aria-hidden="true" className="confetti">
          {Array.from({ length: 40 }, (_, i) => (
            <span
              key={i}
              style={{ left: `${(i * 37) % 100}%`, animationDelay: `${(i % 10) * 0.2}s` }}
            />
          ))}
        </div>
      )}
      <div
        className={`rise relative mx-auto flex max-w-2xl flex-col gap-3 ${shown ? "" : "min-h-full justify-center"}`}
      >
        <p className={`splash ${emptied ? "splash-out" : "splash-cambio"}`}>
          {emptied ? "Out of cards!" : "Cambio!"}
        </p>
        <p className="caller">
          <span
            aria-hidden="true"
            className="badge podium-face"
            data-initials={initials(caller)}
            style={{
              backgroundColor: avatarColor(
                Math.max(
                  0,
                  view.seats.findIndex((s) => s.playerId === callerId),
                ),
              ),
            }}
          />
          <span>
            <b>{caller}</b> {emptied ? "ran out of cards" : "called Cambio"}
          </span>
        </p>
        {shown ? (
          <>
            {winners && winners.length > 0 && (
              <p className="text-center font-display text-3xl text-gold-300">
                {winners.join(" and ")} {winners.length === 1 ? "wins" : "win"} the game
              </p>
            )}
            {children}
            <button
              type="button"
              onClick={onClose}
              className="min-h-11 self-center font-bold underline"
            >
              Back to the table
            </button>
          </>
        ) : (
          <button
            type="button"
            onClick={() => setShown(true)}
            className="min-h-11 self-center font-bold underline"
          >
            Show the scores now
          </button>
        )}
      </div>
    </div>
  );
}
