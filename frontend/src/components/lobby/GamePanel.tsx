"use client";

import { Button } from "@/components/common/Button";
import { Panel } from "@/components/common/Panel";
import { useNow } from "@/hooks/useNow";
import type { GameViewMessage } from "@/types/game";
import { MakeHostButton, RemoveButton } from "./PlayersTable";

interface Props {
  game: GameViewMessage | null;
  me: string | null;
  isHost: boolean;
  clockOffsetMs: number;
  onStepAway: () => void;
  onBack: () => void;
  onGiveTime: (playerId: string) => void;
  onRemove: (playerId: string) => void;
  onMakeHost: (playerId: string) => void;
}

/**
 * While a game runs: who has lost their connection and how long the table waits for them (R-ROOM-04),
 * who is away, and my own "I need a break" button. The host can add time or remove somebody.
 */
export function GamePanel({
  game,
  me,
  isHost,
  clockOffsetMs,
  onStepAway,
  onBack,
  onGiveTime,
  onRemove,
  onMakeHost,
}: Props) {
  const now = useNow(1000);
  if (!game) return null;
  const name = (id: string) => game.names[id] ?? id;
  const mySeat = game.view.seats.find((s) => s.playerId === me);
  const waiting = Object.entries(game.absentUntilEpochMs);
  const away = game.view.seats.filter(
    (s) => s.away && !s.left && !(s.playerId in game.absentUntilEpochMs),
  );
  const secondsLeft = (until: number) =>
    Math.max(0, Math.ceil((until - (now + clockOffsetMs)) / 1000));

  return (
    <Panel title="At the table">
      <div className="flex flex-col gap-3">
        {waiting.map(([id, until]) => (
          <div
            key={id}
            role="status"
            className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-black/25 px-4 py-3"
          >
            <p>
              <b>{name(id)}</b> lost their connection. The game waits{" "}
              <b data-testid={`countdown-${id}`}>{secondsLeft(until)} s</b> for them to come back.
            </p>
            {isHost && id !== me && (
              <span className="flex items-center gap-2">
                <Button
                  look="secondary"
                  type="button"
                  className="px-3 py-1 text-sm"
                  onClick={() => onGiveTime(id)}
                >
                  Give 60 s more
                </Button>
                <RemoveButton name={name(id)} onConfirm={() => onRemove(id)} />
              </span>
            )}
          </div>
        ))}
        {away.map((s) => (
          <div
            key={s.playerId}
            className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-black/25 px-4 py-3"
          >
            <p>
              <b>{name(s.playerId)}</b> is away. Their turns are skipped until they are back.
            </p>
            {isHost && s.playerId !== me && (
              <RemoveButton name={name(s.playerId)} onConfirm={() => onRemove(s.playerId)} />
            )}
          </div>
        ))}
        {isHost && (
          <div className="flex flex-wrap items-center gap-2">
            <p className="text-cream-200">Pass the host role to:</p>
            {game.view.seats
              .filter((s) => s.playerId !== me && !s.left)
              .map((s) => (
                <span key={s.playerId} className="flex items-center gap-1">
                  <b>{name(s.playerId)}</b>
                  <MakeHostButton
                    name={name(s.playerId)}
                    onConfirm={() => onMakeHost(s.playerId)}
                  />
                </span>
              ))}
          </div>
        )}
        {mySeat && !mySeat.left && (
          <div className="flex flex-wrap items-center justify-between gap-3">
            <p className="text-cream-200">
              {mySeat.away
                ? "You are away: your turns are skipped."
                : "Need a break? Step away and come back any time."}
            </p>
            {mySeat.away ? (
              <Button type="button" onClick={onBack}>
                I&apos;m back
              </Button>
            ) : (
              <Button look="secondary" type="button" onClick={onStepAway}>
                Step away
              </Button>
            )}
          </div>
        )}
      </div>
    </Panel>
  );
}
