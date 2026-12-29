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
  // Who has a card in hand on the made-up table: after Draw or Take discard, until Swap or Throw.
  const [holder, setHolder] = useState<string | null>(null);

  const game: GameViewMessage = {
    view: {
      version: 1,
      viewerId: "p_0",
      phase: peek ? "PEEK" : holder ? "AWAITING_PLACEMENT" : "TURN_START",
      round,
      currentPlayerId: holder ?? "p_0",
      drawPileSize: 30,
      discardSize: 3,
      discardTop: CARD,
      seats: NAMES.map((_, i) => ({
        playerId: `p_${i}`,
        left: false,
        away: false,
        slots: [1, 2, 3, 4, 5].map((slot) => ({ slot, state: "FACE_DOWN" as const })),
      })),
      scores: NAMES.map((_, i) => ({ playerId: `p_${i}`, cumulativeScore: 0 })),
      stackWindow: null,
      pendingPower: null,
      heldCard: holder === "p_0" ? { card: CARD, fromDiscard: false } : null,
      reveals: [],
      lastRound: null,
      standings: null,
      allowedActions: [],
    },
    names: Object.fromEntries(NAMES.map((name, i) => [`p_${i}`, name])),
    waitEndsAtEpochMs: null,
    serverTimeEpochMs: 0,
    absentUntilEpochMs: {},
    events: latest,
  };

  return (
    <main className="mx-auto flex w-full max-w-6xl flex-col items-center gap-3 px-4 py-3">
      <div className="fixed top-3 right-3 z-50 flex items-center gap-2">
        <SoundButton />
        <LookPicker />
      </div>
      <div className="flex max-w-3xl flex-wrap justify-center gap-2">
        <button
          type="button"
          className="rounded-xl bg-gold-400 px-3 py-2 font-bold text-ink"
          onClick={() => {
            setPeek(true);
            setRound((r) => r + 1);
          }}
        >
          Deal
        </button>
        {Object.entries(MOVES).map(([label, batch]) => (
          <button
            key={label}
            type="button"
            className="rounded-xl bg-cream px-3 py-2 font-bold text-ink"
            // New objects each time, so the table sees them as new events.
            onClick={() => {
              setPeek(false);
              setHolder(label === "Draw" ? "p_0" : label === "Take discard" ? "p_2" : null);
              const fresh = batch.map((e) => ({ ...e }));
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
