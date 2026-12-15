import { cardText } from "@/lib/cards";
import type { PlayerView } from "@/types/game";

/** The draw pile (count only) and the discard pile (top card as text). */
export function Piles({ view }: { view: PlayerView }) {
  return (
    <div className="flex items-center justify-center gap-6">
      <div className="flex h-24 w-20 flex-col items-center justify-center rounded-xl bg-felt-500 text-center ring-1 ring-white/20">
        <span className="text-xs opacity-70">Draw pile</span>
        <span data-testid="draw-count" className="font-display text-2xl">
          {view.drawPileSize}
        </span>
      </div>
      <div className="flex h-24 w-24 flex-col items-center justify-center rounded-xl bg-cream p-1 text-center text-ink">
        <span className="text-xs opacity-70">Discard ({view.discardSize})</span>
        <span data-testid="discard-top" className="font-bold leading-tight">
          {view.discardTop ? cardText(view.discardTop) : "empty"}
        </span>
      </div>
    </div>
  );
}
