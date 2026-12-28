"use client";

import { CardBack, CardFace } from "@/components/card/art";
import { LookPicker } from "@/components/card/LookPicker";
import { PlayingCard } from "@/components/card/PlayingCard";
import { CARD_STYLES, type CardStyle } from "@/lib/look";

const RANKS = [
  "ACE",
  "TWO",
  "THREE",
  "FOUR",
  "FIVE",
  "SIX",
  "SEVEN",
  "EIGHT",
  "NINE",
  "TEN",
  "JACK",
  "QUEEN",
  "KING",
];
const SUITS = ["SPADES", "HEARTS", "DIAMONDS", "CLUBS"];
const SIZES = ["2.5rem", "3.5rem", "5rem"];

/** Every face and back, for checking by eye. The first block follows my own look; try the button. */
export function CardsPreview() {
  return (
    <main className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-6">
      <h1 className="font-display text-3xl">Cards</h1>
      {/* In the corner, as in the real room, so it takes no space above the table. */}
      <div className="fixed top-3 right-3 z-50">
        <LookPicker />
      </div>
      {SIZES.map((size) => (
        <div
          key={size}
          className="flex flex-wrap gap-1"
          style={{ "--card-w": size } as React.CSSProperties}
        >
          <PlayingCard card={null} />
          {["ACE", "TEN", "JACK", "QUEEN", "KING"].map((rank, i) => (
            <PlayingCard key={rank} card={{ rank, suit: SUITS[i % 4] }} />
          ))}
        </div>
      ))}
      {(Object.keys(CARD_STYLES) as CardStyle[])
        .filter((s) => s !== "classic")
        .map((style) => (
          <section key={style}>
            <h2 className="mb-1 font-bold">{CARD_STYLES[style]}</h2>
            {SUITS.map((suit) => (
              <div key={suit} className="mb-1 flex flex-wrap gap-1">
                {RANKS.map((rank) => (
                  <span key={rank} className="block h-20 w-14">
                    <CardFace
                      style={style as Exclude<CardStyle, "classic">}
                      rank={rank}
                      suit={suit}
                    />
                  </span>
                ))}
                <span className="block h-20 w-14">
                  <CardBack style={style} />
                </span>
              </div>
            ))}
          </section>
        ))}
    </main>
  );
}
