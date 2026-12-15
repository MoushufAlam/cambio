import { isRed, SuitIcon, type Suit } from "./SuitIcon";

interface Props {
  /** Leave out for a face-down card. */
  face?: { rank: string; suit: Suit };
  className?: string;
}

/**
 * A card drawn only for decoration (the home page). The real playing cards, with their faces and
 * animations, are built in Phase 3 and replace this.
 */
export function DecorativeCard({ face, className = "" }: Props) {
  return (
    <div
      aria-hidden="true"
      className={`relative aspect-[5/7] rounded-[10%/7%] shadow-card ${className}`}
    >
      {face ? <Face rank={face.rank} suit={face.suit} /> : <Back />}
    </div>
  );
}

function Face({ rank, suit }: { rank: string; suit: Suit }) {
  const color = isRed(suit) ? "text-ruby" : "text-ink";
  return (
    <div className={`absolute inset-0 rounded-[inherit] border border-black/10 bg-cream ${color}`}>
      {["left-[8%] top-[5%]", "bottom-[5%] right-[8%] rotate-180"].map((place) => (
        <div key={place} className={`absolute ${place} flex flex-col items-center leading-none`}>
          <span className="font-display text-[1.7em] font-bold">{rank}</span>
          <SuitIcon suit={suit} className="mt-[0.1em] size-[1.3em]" />
        </div>
      ))}
      <SuitIcon suit={suit} className="absolute inset-[27%] size-[46%]" />
    </div>
  );
}

function Back() {
  return (
    <div className="absolute inset-0 rounded-[inherit] border-[3px] border-cream bg-felt-700 p-[6%]">
      <div className="size-full rounded-[8%/6%] border-2 border-gold-400/80 bg-[repeating-linear-gradient(45deg,var(--color-felt-600)_0_6px,var(--color-felt-800)_6px_12px)]">
        <div className="grid size-full place-items-center">
          <div className="grid size-[46%] rotate-45 place-items-center rounded-[18%] border-2 border-gold-400 bg-felt-900">
            <SuitIcon suit="spades" className="size-[55%] -rotate-45 text-gold-400" />
          </div>
        </div>
      </div>
    </div>
  );
}
