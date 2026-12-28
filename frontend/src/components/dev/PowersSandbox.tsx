"use client";

import { Sandbox, type Preset } from "@/components/sandbox/Sandbox";

// All sixteen power cards: ten in the two hands, one on the discard pile, five waiting to be drawn.
const POWERS: Preset = {
  hands: [
    ["QUEEN_HEARTS", "KING_HEARTS", "ACE_HEARTS", "JACK_HEARTS", "QUEEN_SPADES"],
    ["KING_SPADES", "ACE_SPADES", "JACK_SPADES", "QUEEN_CLUBS", "KING_CLUBS"],
  ],
  discardTop: "ACE_CLUBS",
  drawPile: ["JACK_CLUBS", "QUEEN_DIAMONDS", "KING_DIAMONDS", "ACE_DIAMONDS", "JACK_DIAMONDS"],
};

/** The sandbox with only power cards and every hand visible, dealt as soon as the page opens. */
export function PowersSandbox() {
  return <Sandbox preset={POWERS} />;
}
