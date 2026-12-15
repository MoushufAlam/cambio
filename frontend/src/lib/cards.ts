import type { CardView } from "@/types/game";

const RANKS: Record<string, string> = {
  ACE: "Ace",
  TWO: "2",
  THREE: "3",
  FOUR: "4",
  FIVE: "5",
  SIX: "6",
  SEVEN: "7",
  EIGHT: "8",
  NINE: "9",
  TEN: "10",
  JACK: "Jack",
  QUEEN: "Queen",
  KING: "King",
};

const SUITS: Record<string, string> = {
  SPADES: "Spades",
  HEARTS: "Hearts",
  DIAMONDS: "Diamonds",
  CLUBS: "Clubs",
};

/** "7 of Hearts": a card as plain text (the real card faces come in Phase 3). */
export function cardText(card: CardView): string {
  return `${RANKS[card.rank] ?? card.rank} of ${SUITS[card.suit] ?? card.suit}`;
}

export function rankText(rank: string): string {
  return RANKS[rank] ?? rank;
}
