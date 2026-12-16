import type { SlotAction } from "@/lib/slotActions";
import { cardText } from "@/lib/cards";
import type { CardView, SlotView } from "@/types/game";

/**
 * One slot of a hand: a "?" box when face down, dashed when empty (R-TURN-07), or the card as text while a
 * reveal is running. Nothing about a hidden card is in the DOM: no rank, suit, label or attribute.
 */
export function SlotBox({
  slot,
  revealed,
  action,
  selected,
  onClick,
}: {
  slot: SlotView;
  revealed: CardView | null;
  action: SlotAction | null;
  selected: boolean;
  onClick: () => void;
}) {
  const empty = slot.state === "EMPTY";
  const look = empty
    ? "border-2 border-dashed border-cream/30 text-cream/30"
    : revealed
      ? "bg-cream text-ink ring-4 ring-gold-400"
      : "bg-felt-500 text-cream ring-1 ring-white/20";
  const content = empty ? "empty" : revealed ? cardText(revealed) : "?";
  const classes = `flex h-20 w-20 flex-col items-center justify-center rounded-xl p-1 text-center text-sm font-bold leading-tight ${look} ${selected ? "outline-4 outline-gold-300" : ""}`;
  const number = <span className="text-xs font-normal opacity-70">slot {slot.slot}</span>;
  if (action && !empty) {
    return (
      <button
        type="button"
        onClick={onClick}
        aria-label={action.label}
        data-slot={slot.slot}
        className={`${classes} cursor-pointer hover:ring-4 hover:ring-gold-300`}
      >
        {number}
        <span aria-hidden="true">{content}</span>
      </button>
    );
  }
  return (
    <div className={classes} data-slot={slot.slot}>
      {number}
      <span>{content}</span>
    </div>
  );
}
