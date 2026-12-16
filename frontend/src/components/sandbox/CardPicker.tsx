import { cardText } from "@/lib/cards";

export const RANKS = [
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
const SUITS = ["HEARTS", "SPADES", "DIAMONDS", "CLUBS"];

/** A dropdown of all 52 cards. An empty value means "any card". */
export function CardPicker({
  label,
  value,
  onChange,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <label className="flex items-center justify-between gap-2 text-sm">
      <span>{label}</span>
      <select
        aria-label={label}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="w-44 rounded-lg bg-cream px-2 py-1 text-ink"
      >
        <option value="">any card</option>
        {RANKS.flatMap((rank) =>
          SUITS.map((suit) => (
            <option key={`${rank}_${suit}`} value={`${rank}_${suit}`}>
              {cardText({ rank, suit })}
            </option>
          )),
        )}
      </select>
    </label>
  );
}
