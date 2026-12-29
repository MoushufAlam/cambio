"use client";

import { useState, useSyncExternalStore } from "react";
import { LookPicker } from "@/components/card/LookPicker";
import { SoundButton } from "@/sound/SoundButton";
import { GameTable } from "@/components/table/GameTable";
import type { GameEvent, GameViewMessage } from "@/types/game";

const NAMES = ["You", "Ravi", "Meena", "Arjun"];
const CARD = { rank: "SEVEN", suit: "CLUBS" };

const MOVES: Record<string, GameEvent[]> = {
  Draw: [{ type: "DREW_FROM_DECK", data: { playerId: "p_0" } }],
  Swap: [{ type: "SWAPPED_INTO_SLOT", data: { playerId: "p_0", slot: "3", ...CARD } }],
  Throw: [{ type: "THREW_DRAWN_CARD", data: { playerId: "p_2", ...CARD } }],
  "Take discard": [{ type: "TOOK_DISCARD", data: { playerId: "p_2", ...CARD } }],
  Stack: [{ type: "CARD_STACKED", data: { playerId: "p_0", slot: "4", ...CARD } }],
  "Wrong stack": [
    { type: "WRONG_STACK_REVEALED", data: { playerId: "p_0", slot: "2", ...CARD } },
    { type: "PENALTY_CARD_DEALT", data: { playerId: "p_0", slot: "5" } },
  ],
  "King swap": [
    { type: "SLOTS_SWAPPED", data: { playerA: "p_0", slotA: "5", playerB: "p_2", slotB: "1" } },
  ],
  Look: [{ type: "SLOT_LOOKED_AT", data: { viewerId: "p_1", ownerId: "p_0", slot: "1" } }],
  Reshuffle: [{ type: "DRAW_PILE_RESHUFFLED", data: { newSize: "30" } }],
  Cambio: [{ type: "CAMBIO_CALLED", data: { playerId: "p_1" } }],
};

/** Every movement, on made-up data, one button each. Nothing is sent anywhere. */
export function AnimationsPreview() {
  const mounted = useSyncExternalStore(
    () => () => {},
    () => true,
    () => false,
  );
  const [events, setEvents] = useState<GameEvent[]>([]);
  const [latest, setLatest] = useState<GameEvent[]>([]);
  const [round, setRound] = useState(1);
  const [peek, setPeek] = useState(false);
  // A penalty card after "Wrong stack", to see that the hand does not move to make room for it.
  const [penalty, setPenalty] = useState(false);
  // A made-up stack time, to see its ring run out.
  const [stackUntil, setStackUntil] = useState<number | null>(null);
  // Who has a card in hand on the made-up table: after Draw or Take discard, until Swap or Throw.
  const [holder, setHolder] = useState<string | null>(null);
  // A made-up end of a round or of the game, to see the announcement and the leaderboard.
  const [ended, setEnded] = useState<"round" | "game" | null>(null);

  const game: GameViewMessage = {
    view: {
      version: 1,
      viewerId: "p_0",
      phase: stackUntil
        ? "STACK_WINDOW"
        : ended
          ? ended === "game"
            ? "GAME_OVER"
            : "ROUND_OVER"
          : peek
            ? "PEEK"
            : holder
              ? "AWAITING_PLACEMENT"
              : "TURN_START",
      round,
      currentPlayerId: holder ?? "p_0",
      drawPileSize: 30,
      discardSize: 3,
      discardTop: CARD,
      seats: NAMES.map((_, i) => ({
        playerId: `p_${i}`,
        left: false,
        away: false,
        slots: (penalty && i === 0 ? [1, 2, 3, 4, 5, 6] : [1, 2, 3, 4, 5]).map((slot) => ({
          slot,
          state: "FACE_DOWN" as const,
        })),
      })),
      scores: NAMES.map((_, i) => ({
        playerId: `p_${i}`,
        cumulativeScore: ended ? [21, 9, 34, 17][i] : 0,
      })),
      stackWindow: stackUntil ? { id: stackUntil, rank: "SEVEN", stackable: true } : null,
      // With a power waiting, stack time has its longest message.
      pendingPower: stackUntil
        ? { rank: "QUEEN", playerId: "p_0", viewedPlayerId: null, viewedSlot: -1 }
        : null,
      heldCard: holder === "p_0" ? { card: CARD, fromDiscard: false } : null,
      reveals: [],
      lastRound: ended
        ? {
            roundNumber: round,
            callerId: "p_1",
            cause: "CALLED",
            callerCorrect: true,
            players: NAMES.map((_, i) => ({
              playerId: `p_${i}`,
              left: false,
              slots: [{ slot: 1, card: CARD }],
              total: 7,
              adjustment: 0,
              roundScore: 7,
              cumulativeScore: [21, 9, 34, 17][i],
            })),
          }
        : null,
      standings:
        ended === "game"
          ? [1, 3, 0, 2].map((i, rank) => ({
              playerId: `p_${i}`,
              cumulativeScore: [21, 9, 34, 17][i],
              rank: rank + 1,
              left: false,
              winner: rank === 0,
            }))
          : null,
      // The buttons a real player would see at this moment, so the layout can be judged.
      allowedActions:
        ended || peek
          ? []
          : stackUntil
            ? ["STACK"]
            : holder === "p_0"
              ? ["DISCARD"]
              : holder
                ? []
                : ["DRAW_DECK", "TAKE_DISCARD", "CALL_CAMBIO", "SKIP_TURN"],
    },
    names: Object.fromEntries(NAMES.map((name, i) => [`p_${i}`, name])),
    waitEndsAtEpochMs: stackUntil,
    serverTimeEpochMs: 0,
    absentUntilEpochMs: {},
    events: latest,
  };

  return (
    <main className="mx-auto flex w-full max-w-6xl flex-col items-center gap-3 px-4 py-3">
      <div className="relative z-50 flex items-center gap-2 self-end">
        <SoundButton />
        <LookPicker />
      </div>
      <div className="flex max-w-3xl flex-wrap justify-center gap-2">
        <button
          type="button"
          className="rounded-xl bg-gold-400 px-3 py-2 font-bold text-ink"
          onClick={() => {
            setEnded(null);
            setStackUntil(null);
            setPeek(true);
            setRound((r) => r + 1);
          }}
        >
          Deal
        </button>
        <button
          type="button"
          className="rounded-xl bg-gold-400 px-3 py-2 font-bold text-ink"
          onClick={() => {
            setEnded(null);
            setPeek(false);
            setStackUntil(Date.now() + 5000);
          }}
        >
          Stack time
        </button>
        {(["round", "game"] as const).map((kind) => (
          <button
            key={kind}
            type="button"
            className="rounded-xl bg-gold-400 px-3 py-2 font-bold text-ink"
            onClick={() => {
              setPeek(false);
              setHolder(null);
              setRound((r) => r + 1);
              setEnded(kind);
              setStackUntil(null);
              setLatest([{ type: "ROUND_SCORED", data: {} }]);
            }}
          >
            {kind === "round" ? "Round end" : "Game end"}
          </button>
        ))}
        {Object.entries(MOVES).map(([label, batch]) => (
          <button
            key={label}
            type="button"
            className="rounded-xl bg-cream px-3 py-2 font-bold text-ink"
            // New objects each time, so the table sees them as new events.
            onClick={() => {
              setEnded(null);
              setStackUntil(null);
              setPeek(false);
              setHolder(label === "Draw" ? "p_0" : label === "Take discard" ? "p_2" : null);
              const fresh = batch.map((e) => ({ ...e }));
              setPenalty(label === "Wrong stack");
              setLatest(fresh);
              setEvents((old) => [...old, ...fresh].slice(-60));
            }}
          >
            {label}
          </button>
        ))}
      </div>
      {mounted && (
        <GameTable
          game={game}
          events={events}
          me="p_0"
          isHost={false}
          clockOffsetMs={0}
          onCommand={() => {}}
        />
      )}
    </main>
  );
}
