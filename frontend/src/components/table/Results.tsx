import { Button } from "@/components/common/Button";
import { cardText } from "@/lib/cards";
import type { PlayerView } from "@/types/game";

/** The scoreboard during play, the round summary with every hand once a round ends (R-CAMBIO-04), and the final ranking. */
export function Results({
  view,
  names,
  isHost,
  onNextRound,
}: {
  view: PlayerView;
  names: Record<string, string>;
  isHost: boolean;
  onNextRound: () => void;
}) {
  const name = (id: string) => names[id] ?? id;
  const last = view.lastRound;
  return (
    <div className="flex flex-col gap-4">
      <table className="w-full text-left">
        <caption className="sr-only">Scores</caption>
        <thead>
          <tr className="text-sm text-cream-200">
            <th scope="col">Player</th>
            <th scope="col">Total points</th>
          </tr>
        </thead>
        <tbody>
          {view.scores.map((s) => (
            <tr key={s.playerId}>
              <td>{name(s.playerId)}</td>
              <td>{s.cumulativeScore}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {last && (
        <section aria-label="Round summary" className="rounded-xl bg-black/25 p-3">
          <h3 className="font-display text-xl text-gold-300">
            Round {last.roundNumber}: {name(last.callerId)}{" "}
            {last.cause === "CALLED" ? "called Cambio" : "emptied their hand"} and was{" "}
            <b>{last.callerCorrect ? "correct" : "wrong"}</b>
          </h3>
          <ul className="mt-2 flex flex-col gap-1">
            {last.players.map((p) => (
              <li key={p.playerId}>
                <b>{name(p.playerId)}</b>:{" "}
                {p.slots.map((s) => cardText(s.card)).join(", ") || "no cards"} = {p.total}
                {p.adjustment !== 0 && ` ${p.adjustment > 0 ? "+" : ""}${p.adjustment}`} → round
                score {p.roundScore}, total {p.cumulativeScore}
              </li>
            ))}
          </ul>
        </section>
      )}
      {view.standings && (
        <section aria-label="Final ranking" className="rounded-xl bg-black/25 p-3">
          <h3 className="font-display text-xl text-gold-300">Final ranking</h3>
          <ol className="mt-2">
            {view.standings.map((s) => (
              <li key={s.playerId}>
                {s.rank}. {name(s.playerId)}: {s.cumulativeScore} points {s.winner && "(winner)"}{" "}
                {s.left && "(left)"}
              </li>
            ))}
          </ol>
        </section>
      )}
      {view.phase === "ROUND_OVER" && isHost && (
        <Button onClick={onNextRound} className="self-center">
          Start the next round
        </Button>
      )}
      {view.phase === "ROUND_OVER" && !isHost && (
        <p className="text-center text-cream-200">Waiting for the host to start the next round.</p>
      )}
    </div>
  );
}
