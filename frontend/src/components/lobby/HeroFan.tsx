import { DecorativeCard } from "@/components/common/DecorativeCard";
import type { Suit } from "@/components/common/SuitIcon";

const FAN: { rank?: string; suit?: Suit; turn: number; lift: number }[] = [
  { rank: "A", suit: "spades", turn: -28, lift: 18 },
  { rank: "K", suit: "hearts", turn: -14, lift: 6 },
  { rank: "Q", suit: "diamonds", turn: 0, lift: 0 },
  { rank: "J", suit: "clubs", turn: 14, lift: 6 },
  { turn: 28, lift: 18 },
];

/** Five cards fanned out like a hand: the four that matter for powers, and one face down. */
export function HeroFan() {
  return (
    <div className="float relative mx-auto mb-10 h-60 w-full max-w-md" aria-hidden="true">
      {FAN.map(({ rank, suit, turn, lift }, i) => (
        <div
          key={i}
          className="absolute bottom-0 left-1/2 w-28 origin-bottom text-[1.05rem] sm:w-32 sm:text-[1.2rem]"
          style={{
            transform: `translateX(-50%) translateY(${lift}px) rotate(${turn}deg)`,
            zIndex: i,
          }}
        >
          <DecorativeCard face={rank && suit ? { rank, suit } : undefined} className="w-full" />
        </div>
      ))}
    </div>
  );
}
