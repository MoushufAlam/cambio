import type { GameEvent, SeatView } from "@/types/game";

// Which sound belongs to which public event, and when. The tunes for the end of a round and of the game are
// played by the results screen as it appears.
// Pure, so it can be tested without a speaker.

export type SoundName =
  | "deal"
  | "draw"
  | "place"
  | "swap"
  | "stack"
  | "wrong"
  | "penalty"
  | "power"
  | "look"
  | "shuffle"
  | "turn"
  | "cambio"
  | "out"
  | "round"
  | "win"
  | "skip"
  | "tick"
  | "hurry";

export interface Cue {
  name: SoundName;
  /** Seconds from now, so the sound lands with the card. */
  wait: number;
}

const cue = (name: SoundName, wait = 0): Cue => ({ name, wait });

const emptied = (seats: SeatView[], playerId: string) =>
  seats.some(
    (s) => s.playerId === playerId && !s.left && s.slots.every((x) => x.state === "EMPTY"),
  );

function cueFor({ type, data }: GameEvent, me: string, seats: SeatView[]): Cue[] {
  switch (type) {
    case "DREW_FROM_DECK":
    case "TOOK_DISCARD":
      return [cue("draw")];
    case "SWAPPED_INTO_SLOT":
      return [cue("swap"), cue("place", 0.25)];
    case "THREW_DRAWN_CARD":
    case "HELD_CARD_RELEASED":
      return [cue("place", 0.2)];
    case "CARD_STACKED":
      return emptied(seats, data.playerId) ? [cue("stack"), cue("out", 0.3)] : [cue("stack")];
    case "WRONG_STACK_REVEALED":
      return [cue("wrong")];
    case "PENALTY_CARD_DEALT":
      return [cue("penalty", 0.45)];
    case "PENALTY_POINTS_GIVEN":
      return [cue("penalty")];
    case "POWER_STARTED":
      return [cue("power")];
    case "SLOT_LOOKED_AT":
      return [cue("look")];
    case "SLOTS_SWAPPED":
      return [cue("swap"), cue("swap", 0.15)];
    case "DRAW_PILE_RESHUFFLED":
      return [cue("shuffle")];
    case "TURN_PASSED":
      return [cue("skip")];
    // A bell only for my own turn, so eight players are not a church.
    case "TURN_STARTED":
      return data.playerId === me ? [cue("turn", 0.35)] : [];
    case "CAMBIO_CALLED":
      return [cue("cambio")];
    default:
      return [];
  }
}

/** The sounds for a batch of new events; silence when so many arrived that the page is catching up. */
export function cuesFor(events: GameEvent[], me: string, seats: SeatView[]): Cue[] {
  return events.length > 10 ? [] : events.flatMap((event) => cueFor(event, me, seats));
}

/** The flicks of a deal: a few quick ones, however many cards there are. */
export const dealCues = (cards: number, seconds: number): Cue[] => {
  const flicks = Math.min(cards, 10);
  return Array.from({ length: flicks }, (_, i) => cue("deal", (i * seconds) / Math.max(1, flicks)));
};
