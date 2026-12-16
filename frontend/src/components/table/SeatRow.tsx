import { slotAction, stackAction, type SlotAction } from "@/lib/slotActions";
import type { PlayerView, RevealView, SeatView } from "@/types/game";
import { SlotBox } from "./SlotBox";

/** One player's hand: the name, their state, and their slots with stable numbers (R-TURN-07). */
export function SeatRow({
  seat,
  view,
  name,
  me,
  reveals,
  kingPick,
  onAction,
  pressed,
  onStack,
}: {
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
}) {
  const isMe = seat.playerId === me;
  const onTurn =
    view.currentPlayerId === seat.playerId &&
    ["TURN_START", "AWAITING_PLACEMENT", "AWAITING_POWER"].includes(view.phase);
  return (
    <li
      aria-label={`${name}'s hand`}
      className={`rounded-2xl bg-felt-800/70 p-3 ring-1 ${onTurn ? "ring-gold-400" : "ring-white/10"} ${seat.left ? "opacity-50" : ""}`}
    >
      <p className="mb-2 flex flex-wrap items-center gap-2 font-bold">
        {name}
        {isMe && <span className="rounded-full bg-cream px-2 text-xs text-ink">You</span>}
        {onTurn && <span className="rounded-full bg-gold-400 px-2 text-xs text-ink">Turn</span>}
        {seat.away && !seat.left && (
          <span className="rounded-full bg-black/30 px-2 text-xs">Away</span>
        )}
        {seat.left && <span className="rounded-full bg-black/30 px-2 text-xs">Left</span>}
      </p>
      <div className="flex flex-wrap gap-2">
        {seat.slots.map((slot) => {
          const reveal = reveals.find((r) => r.ownerId === seat.playerId && r.slot === slot.slot);
          const action = slotAction(view, me, seat.playerId, slot.slot, kingPick);
          const stack = stackAction(view, me, seat.playerId, slot.slot);
          return (
            <div key={slot.slot} className="flex flex-col items-center gap-2">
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
                  className="rounded-full bg-gold-400 px-3 py-1 text-xs font-bold text-ink hover:bg-gold-300 disabled:opacity-40"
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
