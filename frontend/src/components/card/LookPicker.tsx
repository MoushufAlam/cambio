"use client";

import { useState } from "react";
import { useLook } from "@/hooks/useLook";
import { CARD_STYLES, saveLook, TABLES, type CardStyle, type TableColour } from "@/lib/look";
import { CardBack, CardFace } from "./art";

const styles = Object.entries(CARD_STYLES) as [CardStyle, string][];

/** A button that opens my own look choices: cards, card back and table colour (D-061). */
export function LookPicker() {
  const look = useLook();
  const [open, setOpen] = useState(false);
  const choice = (picked: boolean) =>
    `flex flex-col items-center gap-1 rounded-xl p-2 text-xs font-bold ${picked ? "bg-gold-400 text-ink" : "bg-black/30 hover:bg-black/50"}`;

  return (
    <div className="flex w-full flex-col items-center gap-3">
      <button
        type="button"
        aria-expanded={open}
        onClick={() => setOpen(!open)}
        className="rounded-full border-2 border-cream/40 px-4 py-1 font-display text-base font-semibold hover:bg-white/10"
      >
        {open ? "Close look" : "Change my look"}
      </button>
      {open && (
        <div className="flex w-full max-w-3xl flex-col gap-3 rounded-3xl bg-felt-800/95 p-4 shadow-card ring-1 ring-white/10">
          <p className="text-sm text-cream-200">Only your own screen changes.</p>
          <fieldset className="flex flex-wrap gap-2">
            <legend className="mb-1 font-bold">Cards</legend>
            {styles.map(([id, name]) => (
              <button
                key={id}
                type="button"
                aria-pressed={look.cards === id}
                className={choice(look.cards === id)}
                onClick={() => saveLook({ ...look, cards: id })}
              >
                <span aria-hidden="true" className="block h-14 w-10">
                  {id === "classic" ? (
                    <playing-card cid="qh" class="block size-full [&_img]:size-full" />
                  ) : (
                    <CardFace style={id} rank="QUEEN" suit="HEARTS" />
                  )}
                </span>
                {name}
              </button>
            ))}
          </fieldset>
          <fieldset className="flex flex-wrap gap-2">
            <legend className="mb-1 font-bold">Card back</legend>
            <button
              type="button"
              aria-pressed={look.back === "match"}
              className={choice(look.back === "match")}
              onClick={() => saveLook({ ...look, back: "match" })}
            >
              Matches the cards
            </button>
            {styles.map(([id, name]) => (
              <button
                key={id}
                type="button"
                aria-label={`${name} back`}
                aria-pressed={look.back === id}
                className={choice(look.back === id)}
                onClick={() => saveLook({ ...look, back: id })}
              >
                <span aria-hidden="true" className="block h-14 w-10">
                  <CardBack style={id} />
                </span>
              </button>
            ))}
          </fieldset>
          <fieldset className="flex flex-wrap gap-2">
            <legend className="mb-1 font-bold">Table</legend>
            {(Object.keys(TABLES) as TableColour[]).map((id) => (
              <button
                key={id}
                type="button"
                aria-pressed={look.table === id}
                className={choice(look.table === id)}
                onClick={() => saveLook({ ...look, table: id })}
              >
                <span
                  aria-hidden="true"
                  className="block h-6 w-12 rounded-full border-2"
                  style={{ background: TABLES[id].from, borderColor: TABLES[id].rim }}
                />
                {TABLES[id].name}
              </button>
            ))}
          </fieldset>
        </div>
      )}
    </div>
  );
}
