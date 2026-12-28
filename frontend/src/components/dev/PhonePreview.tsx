"use client";

import { useState } from "react";
import { LookPicker } from "@/components/card/LookPicker";
import { PlayingCard } from "@/components/card/PlayingCard";
import { useLook } from "@/hooks/useLook";
import { avatarColor, initials } from "@/lib/avatar";
import { TABLES } from "@/lib/look";
import { handCell } from "@/lib/seats";

const NAMES = ["You", "Ravi", "Meena", "Arjun", "Sana", "Kabir", "Isha", "Dev"];

/**
 * A sketch of how a phone held upright could look (not wired to any game): the others as small hands on top,
 * the piles in the middle, my own hand large at the bottom. For the owner to judge before anything is decided.
 */
export function PhonePreview({ players }: { players: number }) {
  const felt = TABLES[useLook().table];
  const [stacking, setStacking] = useState(false);
  const others = NAMES.slice(1, players);
  const columns =
    others.length <= 1 ? 1 : others.length <= 3 ? others.length : others.length <= 4 ? 2 : 3;
  const small = others.length > 3 ? "1.15rem" : "1.6rem";

  const hand = (width: string, mine: boolean) => (
    <div className="hand" style={{ "--card-w": width } as React.CSSProperties}>
      {[1, 2, 3, 4, 5].map((slot) => (
        <div
          key={slot}
          className="flex flex-col items-center gap-1"
          style={{ gridRow: handCell(slot).row, gridColumn: `${handCell(slot).column} / span 2` }}
        >
          <PlayingCard card={mine && slot === 1 ? { rank: "SEVEN", suit: "CLUBS" } : null} />
          {mine && stacking && (
            <button
              type="button"
              className="min-h-11 w-full rounded-full bg-gold-400 text-xs font-bold text-ink"
            >
              Stack
            </button>
          )}
        </div>
      ))}
    </div>
  );

  return (
    <main
      className="mx-auto flex h-dvh w-full max-w-md flex-col justify-between gap-1 overflow-hidden p-1.5"
      style={{ background: `radial-gradient(${felt.from}, ${felt.to})` }}
    >
      <header className="flex items-center justify-between">
        <span className="font-display text-lg font-semibold">Cambio</span>
        <LookPicker />
      </header>

      <ul
        className="grid gap-1"
        style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}
      >
        {others.map((name, i) => (
          <li key={name} className="flex flex-col items-center gap-1 rounded-xl bg-black/20 py-1">
            <span className="flex items-center gap-1 text-xs font-bold">
              <span
                className="badge"
                data-initials={initials(name)}
                style={{ backgroundColor: avatarColor(i + 1) }}
              />
              {name}
            </span>
            {hand(small, false)}
          </li>
        ))}
      </ul>

      <section className="flex flex-col items-center gap-1 text-center">
        <p className="text-sm font-bold">
          {stacking ? "Stack time: tap Stack under a card" : "Your turn"}
        </p>
        <div className="flex gap-6" style={{ "--card-w": "2.75rem" } as React.CSSProperties}>
          <PlayingCard card={null} />
          <PlayingCard card={{ rank: "QUEEN", suit: "HEARTS" }} />
        </div>
        <div className="flex flex-wrap justify-center gap-2">
          {["Draw a card", "Take discard", "Call Cambio"].map((label) => (
            <button
              key={label}
              type="button"
              className="min-h-11 rounded-xl bg-gold-400 px-3 font-display text-sm font-semibold text-ink"
            >
              {label}
            </button>
          ))}
        </div>
        <button
          type="button"
          onClick={() => setStacking(!stacking)}
          className="text-xs underline opacity-80"
        >
          Preview only: {stacking ? "hide" : "show"} the stack buttons
        </button>
      </section>

      <div className="rounded-2xl bg-black/25 py-1 ring-2 ring-gold-400">
        {hand("3.5rem", true)}
      </div>
    </main>
  );
}
