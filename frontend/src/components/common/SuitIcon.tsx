export type Suit = "spades" | "hearts" | "diamonds" | "clubs";

// Simple original shapes on a 24 x 24 grid.
const PATHS: Record<Suit, string> = {
  hearts:
    "M12 21s-7.5-4.7-9.7-9.3C.7 8.3 2.4 4 6.4 4c2.2 0 3.9 1.2 5.6 3.3C13.7 5.2 15.4 4 17.6 4c4 0 5.7 4.3 4.1 7.7C19.5 16.3 12 21 12 21z",
  diamonds: "M12 2l8 10-8 10-8-10z",
  spades:
    "M12 2C9 7 3 10 3 14.5 3 17.5 5.4 19 7.5 19c1.5 0 2.6-.6 3.5-1.6-.2 1.7-.9 3-2.3 4.1h6.6c-1.4-1.1-2.1-2.4-2.3-4.1.9 1 2 1.6 3.5 1.6 2.1 0 4.5-1.5 4.5-4.5C21 10 15 7 12 2z",
  clubs:
    "M12 2.5a4.3 4.3 0 00-3.7 6.4A4.4 4.4 0 105.5 16c1.3 0 2.4-.5 3.2-1.4-.1 2.5-.9 4.6-2.7 6.1h12c-1.8-1.5-2.6-3.6-2.7-6.1.8.9 1.9 1.4 3.2 1.4a4.4 4.4 0 10-2.8-7.1A4.3 4.3 0 0012 2.5z",
};

export const isRed = (suit: Suit) => suit === "hearts" || suit === "diamonds";

/** A suit shape that takes its colour from the text colour around it. Decorative: hidden from screen readers. */
export function SuitIcon({ suit, className }: { suit: Suit; className?: string }) {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className={className} fill="currentColor">
      <path d={PATHS[suit]} />
    </svg>
  );
}
