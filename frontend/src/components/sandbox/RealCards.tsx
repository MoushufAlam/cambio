import { PlayingCard } from "@/components/card/PlayingCard";
import { cardText } from "@/lib/cards";
import { handCell } from "@/lib/seats";
import type { SandboxHands } from "@/services/sandboxApi";

/** What this player really holds, in the same shape as the hand on the table. Sandbox only. */
export function RealCards({ name, hand }: { name: string; hand: SandboxHands[string] }) {
  return (
    <section
      aria-label={`${name}'s real cards`}
      className="mb-2 rounded-xl border-2 border-dashed border-gold-400/60 bg-black/30 p-2 text-center"
    >
      <p className="mb-1 text-xs font-bold text-gold-300">What {name} really holds (test only)</p>
      <div className="hand [--card-w:2.75rem]">
        {hand.map(({ slot, card }) => (
          <div
            key={slot}
            className="flex flex-col items-center"
            style={{ gridRow: handCell(slot).row, gridColumn: `${handCell(slot).column} / span 2` }}
          >
            <PlayingCard card={card} />
            <span className="text-[0.6rem] leading-tight">slot {slot}</span>
            <span className="sr-only">{cardText(card)}</span>
          </div>
        ))}
      </div>
    </section>
  );
}
