"use client";

import { useState } from "react";
import { MOVEMENTS, type Movement } from "@/animations/timing";
import { useLook } from "@/hooks/useLook";
import { CARD_STYLES, saveLook, TABLES, type CardStyle, type TableColour } from "@/lib/look";
import { saveSound } from "@/sound/settings";
import { useSound } from "@/sound/SoundButton";
import { CardFace } from "./art";

const styles = Object.entries(CARD_STYLES) as [CardStyle, string][];

/**
 * A small button that opens my own look choices over the page: cards and table (D-061). The card back always
 * belongs to the card style (D-067). Nothing below moves when it opens.
 */
export function LookPicker() {
  const look = useLook();
  const sound = useSound();
  const [open, setOpen] = useState(false);
  const choice = (picked: boolean) =>
    `flex flex-col items-center gap-1 rounded-xl p-2 text-xs font-bold ${picked ? "bg-gold-400 text-ink" : "bg-black/30 hover:bg-black/50"}`;

  return (
    <div className="relative">
      <button
        type="button"
        aria-label="Change my look"
        aria-expanded={open}
        onClick={() => setOpen(!open)}
        className="min-h-11 rounded-full border-2 border-cream/40 px-3 font-display text-sm font-semibold hover:bg-white/10"
      >
        Look
      </button>
      {open && (
        <div
          role="dialog"
          aria-label="My look"
          onKeyDown={(e) => e.key === "Escape" && setOpen(false)}
          className="absolute top-full right-0 z-50 mt-2 flex max-h-[75vh] w-[min(30rem,90vw)] flex-col gap-3 overflow-auto rounded-3xl bg-felt-800 p-4 text-left shadow-card ring-1 ring-white/20"
        >
          <div className="flex items-center justify-between">
            <p className="text-sm text-cream-200">Only your own screen changes.</p>
            <button type="button" className="font-bold underline" onClick={() => setOpen(false)}>
              Done
            </button>
          </div>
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
            <legend className="mb-1 font-bold">Card movement</legend>
            {(Object.keys(MOVEMENTS) as Movement[]).map((id) => (
              <button
                key={id}
                type="button"
                aria-pressed={look.movement === id}
                className={choice(look.movement === id)}
                onClick={() => saveLook({ ...look, movement: id })}
              >
                {MOVEMENTS[id].name}
              </button>
            ))}
          </fieldset>
          <label className="flex items-center gap-3 font-bold">
            Sound volume
            <input
              type="range"
              min={0}
              max={100}
              value={Math.round(sound.volume * 100)}
              onChange={(e) => saveSound({ on: true, volume: Number(e.target.value) / 100 })}
              className="flex-1"
            />
          </label>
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
