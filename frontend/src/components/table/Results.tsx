import { PlayingCard } from "@/components/card/PlayingCard";
import { Button } from "@/components/common/Button";
import { avatarColor, initials } from "@/lib/avatar";
import { cardText } from "@/lib/cards";
import type { PlayerView } from "@/types/game";
import { Podium } from "./Podium";

/**
 * The leaderboard (lowest total wins), every hand once a round ends (R-CAMBIO-04) and the final ranking.
 * Cards are drawn for the eye; the same facts are written out for screen readers.
 */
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
  // Seat order gives each player the same badge colour as on the table.
  const colour = (id: string) =>
    avatarColor(
      Math.max(
        0,
        view.seats.findIndex((s) => s.playerId === id),
      ),
    );
  const badge = (id: string) => (
    <span
      aria-hidden="true"
      className="badge shrink-0"
      data-initials={initials(name(id))}
      style={{ backgroundColor: colour(id) }}
    />
  );
  const board = [...view.scores].sort((a, b) => a.cumulativeScore - b.cumulativeScore);
  const roundScore = (id: string) => last?.players.find((p) => p.playerId === id)?.roundScore;

  return (
    <div className="flex flex-col gap-4">
      {/* Nobody is on top before a round has been scored. */}
      {last && (
        <Podium
          places={board.map((s) => ({
            playerId: s.playerId,
            name: name(s.playerId),
            points: s.cumulativeScore,
            place: 1 + board.filter((o) => o.cumulativeScore < s.cumulativeScore).length,
            seat: Math.max(
              0,
              view.seats.findIndex((x) => x.playerId === s.playerId),
            ),
          }))}
        />
      )}
      <table className="w-full border-separate border-spacing-y-1 text-left">
        <caption className="sr-only">Scores</caption>
        <thead>
          <tr className="text-xs text-cream-200">
            <th scope="col" className="w-10 px-2">
              Place
            </th>
            <th scope="col">Player</th>
            {last && (
              <th scope="col" className="text-right">
                This round
              </th>
            )}
            <th scope="col" className="px-3 text-right">
              Total points
            </th>
          </tr>
        </thead>
        <tbody>
          {board.map((s, row) => {
            // Equal totals share a place.
            const place = 1 + board.filter((o) => o.cumulativeScore < s.cumulativeScore).length;
            return (
              <tr
                key={s.playerId}
                className={`score-row ${place === 1 ? "leader" : "bg-black/25"}`}
                style={{ animationDelay: `${0.3 + row * 0.12}s` }}
              >
                <td className="rounded-l-xl px-2 py-1 text-center font-display text-lg">{place}</td>
                <td className="py-1">
                  <span className="flex items-center gap-2 font-bold">
                    {badge(s.playerId)}
                    {name(s.playerId)}
                    {last?.callerId === s.playerId && (
                      <span
                        aria-hidden="true"
                        className={last.callerCorrect ? "call-right" : "call-wrong"}
                      />
                    )}
                  </span>
                </td>
                {last && (
                  <td className="text-right text-sm">
                    {roundScore(s.playerId) === undefined ? "" : `+${roundScore(s.playerId)}`}
                  </td>
                )}
                <td className="rounded-r-xl px-3 text-right font-display text-2xl">
                  {s.cumulativeScore}
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
      {last && (
        <section aria-label="Round summary" className="rounded-xl bg-black/25 p-3">
          <h3 className="font-display text-xl text-gold-300">
            Round {last.roundNumber}: {name(last.callerId)}{" "}
            {last.cause === "CALLED" ? "called Cambio" : "emptied their hand"} and was{" "}
            <b>{last.callerCorrect ? "correct" : "wrong"}</b>
          </h3>
          <ul className="mt-2 flex flex-col gap-2">
            {last.players.map((p) => (
              <li key={p.playerId} className="flex flex-wrap items-center gap-x-3 gap-y-1">
                {/* The words first: the whole fact in one sentence. */}
                <span className="sr-only">
                  {name(p.playerId)}:{" "}
                  {p.slots.map((s) => cardText(s.card)).join(", ") || "no cards"} = {p.total}
                  {p.adjustment !== 0 && ` ${p.adjustment > 0 ? "+" : ""}${p.adjustment}`} → round
                  score {p.roundScore}, total {p.cumulativeScore}
                </span>
                <span aria-hidden="true" className="flex w-28 items-center gap-2 font-bold">
                  {badge(p.playerId)}
                  <span className="truncate">{name(p.playerId)}</span>
                </span>
                <span aria-hidden="true" className="flex flex-wrap gap-1 [--card-w:2.4rem]">
                  {p.slots.length === 0 && <span className="text-sm italic">no cards</span>}
                  {p.slots.map((s, i) => (
                    <span
                      key={s.slot}
                      className="flip-in"
                      style={{ animationDelay: `${0.25 + i * 0.09}s` }}
                    >
                      <PlayingCard card={s.card} />
                    </span>
                  ))}
                </span>
                <span aria-hidden="true" className="ml-auto text-sm">
                  {p.total}
                  {p.adjustment !== 0 && ` ${p.adjustment > 0 ? "+" : ""}${p.adjustment}`} ={" "}
                  <b className="font-display text-lg text-gold-300">{p.roundScore}</b>
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}
      {view.standings && (
        <section aria-label="Final ranking" className="rounded-xl bg-black/25 p-3">
          <h3 className="font-display text-xl text-gold-300">Final ranking</h3>
          <ol className="mt-2 flex flex-col gap-1">
            {view.standings.map((s) => (
              <li
                key={s.playerId}
                className={`flex items-center gap-2 ${s.winner ? "font-display text-xl text-gold-300" : ""}`}
              >
                {badge(s.playerId)}
                <span>
                  {s.rank}. {name(s.playerId)}: {s.cumulativeScore} points {s.winner && "(winner)"}{" "}
                  {s.left && "(left)"}
                </span>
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
