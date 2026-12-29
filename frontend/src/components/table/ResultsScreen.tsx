import type { ReactNode } from "react";
import type { PlayerView } from "@/types/game";

/**
 * The results over the table when a round or the game ends. A called Cambio and an emptied hand open with
 * different headlines (R-CAMBIO-06), and the end of the game names the winner.
 */
export function ResultsScreen({
  view,
  names,
  fixed,
  onClose,
  children,
}: {
  view: PlayerView;
  names: Record<string, string>;
  /** Cover the whole window (the waiting room), not just this table. */
  fixed?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  const winners = view.standings
    ?.filter((s) => s.winner)
    .map((s) => names[s.playerId] ?? s.playerId);
  const emptied = view.lastRound?.cause === "EMPTY_HAND";
  return (
    <div
      role="dialog"
      aria-label="Round results"
      className={`${fixed ? "fixed" : "absolute"} inset-0 z-[60] overflow-auto rounded-3xl bg-felt-950 p-3`}
    >
      {winners && (
        <div aria-hidden="true" className="confetti">
          {Array.from({ length: 24 }, (_, i) => (
            <span
              key={i}
              style={{ left: `${(i * 41) % 100}%`, animationDelay: `${(i % 8) * 0.22}s` }}
            />
          ))}
        </div>
      )}
      <div className="rise relative mx-auto flex max-w-2xl flex-col gap-3">
        <p className={`splash ${emptied ? "splash-out" : "splash-cambio"}`}>
          {emptied ? "Out of cards!" : "Cambio!"}
        </p>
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
      </div>
    </div>
  );
}
