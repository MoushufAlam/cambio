import { heldAnchor } from "@/animations/plan";
import { PlayingCard } from "@/components/card/PlayingCard";
import { cardText } from "@/lib/cards";
import type { PlayerView } from "@/types/game";

/** The draw pile (backs, thicker the more cards it holds) and the discard pile (top card face up). */
export function Piles({ view }: { view: PlayerView }) {
  const layers = Math.min(5, Math.ceil(view.drawPileSize / 10));
  return (
    <div className="flex items-end justify-center gap-4 [--card-w:3.25rem]">
      {/* As wide as the held card on the other side, so the piles stay in the middle. */}
      <span aria-hidden="true" className="w-(--card-w) shrink-0" />
      <div className="flex w-16 shrink-0 flex-col items-center gap-1 whitespace-nowrap">
        <span data-anchor="deck" className="relative block">
          {Array.from({ length: Math.max(0, layers - 1) }, (_, i) => (
            <span
              key={i}
              aria-hidden="true"
              className="absolute inset-0 rounded-lg border border-black/40 bg-black/30"
              style={{ translate: `${(layers - 1 - i) * 2}px ${(layers - 1 - i) * 2}px` }}
            />
          ))}
          <span className="relative block">
            {view.drawPileSize > 0 ? (
              <PlayingCard card={null} />
            ) : (
              <span className="block aspect-[5/7] w-(--card-w) rounded-lg border-2 border-dashed border-cream/30" />
            )}
          </span>
        </span>
        <span className="text-xs">
          Draw pile <b data-testid="draw-count">{view.drawPileSize}</b>
        </span>
      </div>
      <div className="flex w-16 shrink-0 flex-col items-center gap-1 whitespace-nowrap">
        <span data-anchor="discard" className="block">
          {view.discardTop ? (
            <PlayingCard card={view.discardTop} />
          ) : (
            <span className="block aspect-[5/7] w-(--card-w) rounded-lg border-2 border-dashed border-cream/30" />
          )}
        </span>
        <span className="text-xs">Discard ({view.discardSize})</span>
        <span data-testid="discard-top" className="sr-only">
          {view.discardTop ? cardText(view.discardTop) : "empty"}
        </span>
      </div>
      {/* Always there, empty until a card is held. */}
      <div className="flex w-(--card-w) shrink-0 flex-col items-center gap-1">
        {view.heldCard && view.currentPlayerId === view.viewerId && (
          <>
            <span
              data-anchor={heldAnchor(view.viewerId)}
              className="block rotate-6 rounded-lg ring-4 ring-gold-400"
            >
              <PlayingCard card={view.heldCard.card} />
            </span>
            <span className="text-xs font-bold whitespace-nowrap text-gold-300">In hand</span>
          </>
        )}
      </div>
    </div>
  );
}
