import type { CardView, GameEvent, SeatView } from "@/types/game";
import { FAST_FORWARD_AFTER } from "./timing";

// Turns public events into moves. Pure, so it can be tested without a screen. A move names places on the
// table (anchors) and carries a card only when the event made that card public (H2).

export type Anchor = string;
export const DECK: Anchor = "deck";
export const DISCARD: Anchor = "discard";
export const handAnchor = (playerId: string): Anchor => `hand-${playerId}`;
/** Where the card a player is holding is shown, until they put it somewhere (B-0009). */
export const heldAnchor = (playerId: string): Anchor => `held-${playerId}`;
export const slotAnchor = (playerId: string, slot: number | string): Anchor =>
  `slot-${playerId}-${slot}`;

export type Move =
  | { kind: "fly"; from: Anchor; to: Anchor; card: CardView | null; wait: number }
  | { kind: "shake"; at: Anchor; wait: number }
  | { kind: "look"; at: Anchor; wait: number }
  | { kind: "banner"; playerId: string; about: "cambio" | "out"; wait: number };

const card = (data: Record<string, string>): CardView | null =>
  data.rank && data.suit ? { rank: data.rank, suit: data.suit } : null;

const fly = (from: Anchor, to: Anchor, face: CardView | null = null, wait = 0): Move => ({
  kind: "fly",
  from,
  to,
  card: face,
  wait,
});

const handIsEmpty = (seats: SeatView[], playerId: string) =>
  seats.some(
    (s) => s.playerId === playerId && !s.left && s.slots.every((x) => x.state === "EMPTY"),
  );

function movesFor({ type, data }: GameEvent, seats: SeatView[]): Move[] {
  switch (type) {
    case "DREW_FROM_DECK":
      return [fly(DECK, heldAnchor(data.playerId))];
    case "TOOK_DISCARD":
      return [fly(DISCARD, heldAnchor(data.playerId), card(data))];
    case "SWAPPED_INTO_SLOT": {
      const slot = slotAnchor(data.playerId, data.slot);
      return [fly(heldAnchor(data.playerId), slot), fly(slot, DISCARD, card(data))];
    }
    case "THREW_DRAWN_CARD":
    case "HELD_CARD_RELEASED":
      return [fly(heldAnchor(data.playerId), DISCARD, card(data))];
    case "CARD_STACKED": {
      const thrown = fly(slotAnchor(data.playerId, data.slot), DISCARD, card(data));
      // R-CAMBIO-06: the stack that empties a hand is announced at once.
      return handIsEmpty(seats, data.playerId)
        ? [thrown, { kind: "banner", playerId: data.playerId, about: "out", wait: 0 }]
        : [thrown];
    }
    case "WRONG_STACK_REVEALED":
      return [{ kind: "shake", at: slotAnchor(data.playerId, data.slot), wait: 0 }];
    case "PENALTY_CARD_DEALT":
      return [fly(DECK, slotAnchor(data.playerId, data.slot), null, 0.35)];
    case "SLOTS_SWAPPED": {
      const a = slotAnchor(data.playerA, data.slotA);
      const b = slotAnchor(data.playerB, data.slotB);
      return [fly(a, b), fly(b, a)];
    }
    case "SLOT_LOOKED_AT":
      return [{ kind: "look", at: slotAnchor(data.ownerId, data.slot), wait: 0 }];
    case "DRAW_PILE_RESHUFFLED":
      return [0, 1, 2, 3].map((i) => fly(DISCARD, DECK, null, i * 0.07));
    case "CAMBIO_CALLED":
      return [{ kind: "banner", playerId: data.playerId, about: "cambio", wait: 0 }];
    default:
      return [];
  }
}

/** The moves for a batch of new events; nothing when so many arrived that the page is clearly catching up. */
export function planMoves(events: GameEvent[], seats: SeatView[] = []): Move[] {
  return events.length > FAST_FORWARD_AFTER ? [] : events.flatMap((e) => movesFor(e, seats));
}

/** One card at a time to every seat in turn, as at a real table (R-SETUP-03). */
export function planDeal(seats: SeatView[], stagger: number, limit: number): Move[] {
  const playing = seats.filter((s) => !s.left);
  const rounds = Math.max(0, ...playing.map((s) => s.slots.length));
  const targets: Anchor[] = [];
  for (let i = 0; i < rounds; i++) {
    for (const seat of playing) {
      const slot = seat.slots[i];
      if (slot?.state === "FACE_DOWN") targets.push(slotAnchor(seat.playerId, slot.slot));
    }
  }
  const gap = targets.length > 1 ? Math.min(stagger, limit / (targets.length - 1)) : 0;
  return targets.map((to, i) => fly(DECK, to, null, i * gap));
}
