import { slotAction, stackAction, type SlotAction } from "@/lib/slotActions";
import type { PlayerView, RevealView, SeatView } from "@/types/game";
import { handAnchor, heldAnchor, slotAnchor } from "@/animations/plan";
import { PlayingCard } from "@/components/card/PlayingCard";
import { EmoteBubble, type Emotes } from "@/components/chat/EmoteBubble";
import { avatarColor, initials } from "@/lib/avatar";
import { cardText } from "@/lib/cards";
import { handCell, type Place } from "@/lib/seats";
import { SlotBox } from "./SlotBox";

/** One player's hand: the name, their state, and their slots with stable numbers (R-TURN-07). */
export function SeatRow({
  place,
  colour,
  seat,
  view,
  name,
  me,
  reveals,
  kingPick,
  onAction,
  pressed,
  onStack,
  emote,
}: {
  place: Place;
  /** Seat number in the list, which gives each player their own badge colour. */
  colour: number;
  seat: SeatView;
  view: PlayerView;
  name: string;
  me: string;
  reveals: RevealView[];
  kingPick: number | null;
  onAction: (action: SlotAction) => void;
  /** Stack buttons already pressed in this window: one press per slot (B-0004). */
  pressed: ReadonlySet<string>;
  onStack: (stack: NonNullable<ReturnType<typeof stackAction>>) => void;
  emote?: Emotes[string];
}) {
  const isMe = seat.playerId === me;
  const out = !seat.left && seat.slots.length > 0 && seat.slots.every((s) => s.state === "EMPTY");
  // Mine is shown beside the piles; for others a card beside their name: face up if it came from the discard
  // pile (everyone saw it, R-TURN-02), a back if they drew it.
  const holding =
    !isMe && view.phase === "AWAITING_PLACEMENT" && view.currentPlayerId === seat.playerId;
  const onTurn =
    view.currentPlayerId === seat.playerId &&
    ["TURN_START", "AWAITING_PLACEMENT", "AWAITING_POWER"].includes(view.phase);
  return (
    <li
      aria-label={`${name}'s hand`}
      data-side={place.side}
      data-anchor={handAnchor(seat.playerId)}
      data-turn={onTurn || undefined}
      style={{ "--col": place.column, "--row": place.row } as React.CSSProperties}
      className={`seat relative max-w-full min-w-0 self-center justify-self-center rounded-2xl px-2 py-1 ${isMe ? "[--card-w:3.25rem]" : "[--card-w:2.5rem]"} ${seat.left ? "opacity-50" : ""}`}
    >
      <EmoteBubble shown={emote} />
      {holding && (
        <span
          data-anchor={heldAnchor(seat.playerId)}
          className={`absolute -top-2 -right-4 z-10 block rotate-12 ${view.heldCard ? "[--card-w:2.5rem]" : "[--card-w:2rem]"}`}
        >
          <PlayingCard card={view.heldCard?.card ?? null} />
          {view.heldCard && <span className="sr-only">{cardText(view.heldCard.card)}</span>}
        </span>
      )}
      {/* Whose turn it is shows on the name only: penalty cards can make a hand wider than its seat. */}
      <p
        className={`nameplate relative mx-auto mb-1 flex w-fit max-w-full items-center justify-center gap-2 rounded-full pr-3 pl-0.5 text-sm font-bold whitespace-nowrap ${onTurn ? "bg-gold-400 text-ink" : ""}`}
      >
        {/* Drawn by CSS from the attribute, so the badge is decoration and not part of the text. */}
        <span
          aria-hidden="true"
          className="badge"
          data-initials={initials(name)}
          style={{ backgroundColor: avatarColor(colour) }}
        />
        {/* A long name is cut short rather than pushing into the next seat; hovering shows it all. */}
        <span title={name} className="max-w-48 min-w-0 truncate">
          {name}
        </span>
        {isMe && <span className="sr-only">You</span>}
        {onTurn && <span className="sr-only">Turn</span>}
        {out && <span className="out-tag">Out of cards</span>}
        {seat.away && !seat.left && (
          <span className="rounded-full bg-black/30 px-2 text-xs">Away</span>
        )}
        {seat.left && <span className="rounded-full bg-black/30 px-2 text-xs">Left</span>}
      </p>
      {/* Two rows: the peek slots below, the unknown ones above. Kept in slot order in the page. */}
      <div className="hand">
        {seat.slots.map((slot) => {
          const reveal = reveals.find((r) => r.ownerId === seat.playerId && r.slot === slot.slot);
          const action = slotAction(view, me, seat.playerId, slot.slot, kingPick);
          const stack = stackAction(view, me, seat.playerId, slot.slot);
          return (
            <div
              key={slot.slot}
              data-anchor={slotAnchor(seat.playerId, slot.slot)}
              className="relative flex flex-col items-center"
              style={{
                gridRow: handCell(slot.slot).row,
                gridColumn: `${handCell(slot.slot).column} / span 2`,
              }}
            >
              <SlotBox
                slot={slot}
                revealed={reveal?.card ?? null}
                action={action}
                selected={isMe && kingPick === slot.slot}
                onClick={() => action && onAction(action)}
              />
              {stack && (
                <button
                  type="button"
                  aria-label={stack.label}
                  disabled={pressed.has(stack.key)}
                  onClick={() => onStack(stack)}
                  // Laid over the card's lower edge: it takes no room, so no hand grows when stack time starts.
                  className="absolute -bottom-1 z-10 rounded-full bg-gold-400 px-2 py-1 text-xs font-bold text-ink shadow-md hover:bg-gold-300 disabled:opacity-40"
                >
                  Stack
                </button>
              )}
            </div>
          );
        })}
      </div>
    </li>
  );
}
