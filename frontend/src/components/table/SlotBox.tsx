import { Turning } from "@/animations/Turning";
import { PlayingCard } from "@/components/card/PlayingCard";
import { cardText } from "@/lib/cards";
import type { SlotAction } from "@/lib/slotActions";
import type { CardView, SlotView } from "@/types/game";

/**
 * One slot of a hand: a card back when face down, a dashed outline when empty (R-TURN-07), or the card's face
 * while a reveal is running. Nothing about a hidden card is in the DOM: no rank, suit, label or attribute.
 * The words next to the picture are for screen readers and tests.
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
  const ring = selected ? "outline-4 outline-gold-300" : revealed ? "ring-4 ring-gold-400" : "";
  // The position says which slot it is; the number is for screen readers.
  const number = <span className="sr-only">slot {slot.slot}</span>;
  const picture = empty ? (
    <span className="grid aspect-[5/7] w-(--card-w,3.5rem) place-items-center rounded-lg border-2 border-dashed border-cream/30 text-[0.65rem] text-cream/40">
      empty
    </span>
  ) : (
    <>
      <Turning face={revealed ? cardText(revealed) : "back"}>
        <PlayingCard card={revealed} />
      </Turning>
      <span className="sr-only">{revealed ? cardText(revealed) : "?"}</span>
    </>
  );
  const box = `relative flex flex-col items-center rounded-lg ${ring}`;
  if (action && !empty) {
    return (
      <button
        type="button"
        onClick={onClick}
        aria-label={action.label}
        data-slot={slot.slot}
        className={`${box} cursor-pointer transition hover:-translate-y-1 hover:ring-4 hover:ring-gold-300`}
      >
        {number}
        <span aria-hidden="true">{picture}</span>
      </button>
    );
  }
  return (
    <div className={box} data-slot={slot.slot}>
      {number}
      {picture}
    </div>
  );
}
