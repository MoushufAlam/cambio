"use client";

import { useState, useSyncExternalStore } from "react";
import { LookPicker } from "@/components/card/LookPicker";
import { GameTable } from "@/components/table/GameTable";
import type { GameViewMessage } from "@/types/game";

const NAMES = ["You", "Ravi", "Meena", "Arjun", "Sana", "Kabir", "Isha", "Twenty letter name x"];

/** The table with made-up data for any number of players from 2 to 8. Nothing is sent anywhere. */
export function TablePreview({ players }: { players: number }) {
  const ids = NAMES.slice(0, players).map((_, i) => `p_${i}`);
  // Drawn only in the browser, so the made-up countdown does not differ between server and page.
  const mounted = useSyncExternalStore(
    () => () => {},
    () => true,
    () => false,
  );
  const [until] = useState(() => Date.now() + 30_000);
  const game: GameViewMessage = {
    view: {
      version: 1,
      viewerId: "p_0",
      phase: "TURN_START",
      round: 1,
      currentPlayerId: "p_0",
      drawPileSize: 52 - players * 5 - 1,
      discardSize: 1,
      discardTop: { rank: "QUEEN", suit: "HEARTS" },
      seats: ids.map((playerId, i) => ({
        playerId,
        left: false,
        away: i === 4,
        // one empty slot and one penalty card, to see both
        slots: Array.from({ length: i === 1 ? 6 : 5 }, (_, s) => ({
          slot: s + 1,
          state: i === 2 && s === 1 ? "EMPTY" : "FACE_DOWN",
        })),
      })),
      scores: ids.map((playerId, i) => ({ playerId, cumulativeScore: i * 7 })),
      stackWindow: null,
      pendingPower: null,
      heldCard: null,
      reveals: [
        {
          ownerId: "p_0",
          slot: 1,
          card: { rank: "SEVEN", suit: "CLUBS" },
          expiresAtEpochMs: until,
        },
      ],
      lastRound: null,
      standings: null,
      allowedActions: ["DRAW_DECK", "TAKE_DISCARD", "CALL_CAMBIO"],
    },
    names: Object.fromEntries(ids.map((id, i) => [id, NAMES[i]])),
    waitEndsAtEpochMs: null,
    serverTimeEpochMs: 0,
    absentUntilEpochMs: {},
    events: [],
  };
  return (
    <main className="mx-auto flex w-full max-w-6xl flex-col items-center gap-4 px-4 py-4">
      {/* In the corner, as in the real room, so it takes no space above the table. */}
      <div className="fixed top-3 right-3 z-50">
        <LookPicker />
      </div>
      {mounted && (
        <GameTable
          game={game}
          events={[]}
          me="p_0"
          isHost={false}
          clockOffsetMs={0}
          onCommand={() => {}}
        />
      )}
    </main>
  );
}
