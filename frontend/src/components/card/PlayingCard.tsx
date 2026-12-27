"use client";

import { useLook } from "@/hooks/useLook";
import type { CardView } from "@/types/game";
import { CardBack, CardFace } from "./art";

const SHORT_RANK: Record<string, string> = {
  ACE: "a",
  TWO: "2",
  THREE: "3",
  FOUR: "4",
  FIVE: "5",
  SIX: "6",
  SEVEN: "7",
  EIGHT: "8",
  NINE: "9",
  TEN: "t",
  JACK: "j",
  QUEEN: "q",
  KING: "k",
};

/**
 * One card in my chosen look. Without a card it is a back, and then nothing about any card is in the page
 * (R-SEC-02): the caller only passes a card the server allowed this player to see. It is picture only; the
 * caller provides the words for screen readers.
 */
export function PlayingCard({ card }: { card: CardView | null }) {
  const look = useLook();
  let picture;
  if (!card) {
    picture = <CardBack style={look.back === "match" ? look.cards : look.back} />;
  } else if (look.cards === "classic") {
    // CardMeister's element, loaded from public/vendor by the layout.
    picture = (
      <playing-card
        cid={`${SHORT_RANK[card.rank]}${card.suit[0].toLowerCase()}`}
        class="block size-full"
      />
    );
  } else {
    picture = <CardFace style={look.cards} rank={card.rank} suit={card.suit} />;
  }
  return (
    <span
      aria-hidden="true"
      className="block aspect-[5/7] w-(--card-w,3.5rem) drop-shadow-[0_4px_0_rgb(0_0_0/0.3)] [&_img]:size-full"
    >
      {picture}
    </span>
  );
}
