import { Button } from "@/components/common/Button";
import { cardText } from "@/lib/cards";
import type { PlayerView } from "@/types/game";

/** The turn buttons. Each one shows only when the server listed it in allowedActions (H3). */
export function ActionBar({
  view,
  onSend,
}: {
  view: PlayerView;
  onSend: (
    type: "DRAW_DECK" | "TAKE_DISCARD" | "DISCARD" | "CALL_CAMBIO" | "SKIP_POWER" | "SKIP_TURN",
  ) => void;
}) {
  const allowed = view.allowedActions;
  // Others may see a card taken from the discard pile (R-TURN-02); only its holder is told "you hold".
  const held = view.currentPlayerId === view.viewerId ? view.heldCard : null;
  return (
    <div className="flex flex-wrap items-center justify-center gap-2">
      {held && (
        <p className="sr-only">
          You hold: {cardText(held.card)} {held.fromDiscard ? "(from the discard pile)" : ""}
        </p>
      )}
      {allowed.includes("DRAW_DECK") && (
        <Button size="small" onClick={() => onSend("DRAW_DECK")}>
          Draw a card
        </Button>
      )}
      {allowed.includes("TAKE_DISCARD") && (
        <Button
          size="small"
          look="secondary"
          onClick={() => onSend("TAKE_DISCARD")}
          aria-label={`Take the discard${view.discardTop ? ` (${cardText(view.discardTop)})` : ""}`}
        >
          Take discard
        </Button>
      )}
      {allowed.includes("DISCARD") && (
        <Button size="small" look="secondary" onClick={() => onSend("DISCARD")}>
          Throw it away
        </Button>
      )}
      {allowed.includes("SKIP_POWER") && (
        <Button size="small" look="secondary" onClick={() => onSend("SKIP_POWER")}>
          Skip the power
        </Button>
      )}
      {allowed.includes("SKIP_TURN") && (
        <Button size="small" look="secondary" onClick={() => onSend("SKIP_TURN")}>
          {held ? "Put it back (skip turn)" : "Skip turn"}
        </Button>
      )}
      {allowed.includes("CALL_CAMBIO") && (
        <Button size="small" look="light" onClick={() => onSend("CALL_CAMBIO")}>
          Call Cambio
        </Button>
      )}
    </div>
  );
}
