import { rankText } from "./cards";
import type { CommandPayload, CommandType, PlayerView } from "@/types/game";

/**
 * What clicking a slot box does right now. This only maps a click to a command the server already said
 * is allowed (view.allowedActions); it never decides legality (H3). The server still checks everything.
 */
export type SlotAction =
  | { kind: "send"; label: string; type: CommandType; payload: CommandPayload }
  | { kind: "pick"; label: string; slot: number };

export function slotAction(
  view: PlayerView,
  me: string,
  ownerId: string,
  slot: number,
  kingPick: number | null,
): SlotAction | null {
  const seat = view.seats.find((s) => s.playerId === ownerId);
  const occupied = seat?.slots.find((s) => s.slot === slot)?.state === "FACE_DOWN";
  if (!occupied || seat?.left) return null;
  const allowed = view.allowedActions;
  const mine = ownerId === me;

  if (mine && allowed.includes("SWAP")) {
    return { kind: "send", label: `Swap into slot ${slot}`, type: "SWAP", payload: { slot } };
  }
  if (allowed.includes("USE_POWER") && view.pendingPower) {
    return powerAction(view, ownerId, slot, mine, kingPick);
  }
  return null;
}

/**
 * Stacking is a button of its own, never a click on the slot box: the box is what a player clicks to swap or
 * to use a power, and a second click there must not turn into a wrong stack and a penalty card (B-0004).
 */
export function stackAction(
  view: PlayerView,
  me: string,
  ownerId: string,
  slot: number,
): { label: string; payload: CommandPayload; key: string } | null {
  if (ownerId !== me || !view.stackWindow || !view.allowedActions.includes("STACK")) return null;
  const seat = view.seats.find((s) => s.playerId === ownerId);
  if (seat?.slots.find((s) => s.slot === slot)?.state !== "FACE_DOWN") return null;
  return {
    label: `Stack slot ${slot}`,
    payload: { slot, windowId: view.stackWindow.id },
    key: `${view.round}:${view.stackWindow.id}:${slot}`,
  };
}

function powerAction(
  view: PlayerView,
  ownerId: string,
  slot: number,
  mine: boolean,
  kingPick: number | null,
): SlotAction | null {
  const power = view.pendingPower!;
  const target = { targetPlayerId: ownerId, targetSlot: slot };
  switch (power.rank) {
    case "QUEEN":
      return mine ? send(`Look at your slot ${slot}`, { slot }) : null;
    case "JACK":
      return mine ? null : send(`Look at slot ${slot}`, target);
    case "ACE":
      if (power.viewedPlayerId === null) return mine ? null : send(`Look at slot ${slot}`, target);
      return mine ? send(`Swap with your slot ${slot}`, { slot }) : null;
    case "KING":
      if (mine) return { kind: "pick", label: `Swap your slot ${slot}`, slot };
      return kingPick === null
        ? null
        : send(`Swap with slot ${slot}`, { slot: kingPick, ...target });
    default:
      return null;
  }
}

const send = (label: string, payload: CommandPayload): SlotAction => ({
  kind: "send",
  label,
  type: "USE_POWER",
  payload,
});

/** One plain sentence telling the player what to do next. */
export function prompt(
  view: PlayerView,
  me: string,
  names: Record<string, string>,
  kingPick: number | null,
): string {
  const turnOf = names[view.currentPlayerId] ?? view.currentPlayerId;
  const allowed = view.allowedActions;
  switch (view.phase) {
    case "PEEK":
      return "Look at your two bottom cards (slots 1 and 2) and remember them. They are hidden soon.";
    case "TURN_START":
      return allowed.includes("DRAW_DECK")
        ? "Your turn: draw a card, take the top discard or call Cambio."
        : `${turnOf} is playing.`;
    case "AWAITING_PLACEMENT":
      return allowed.includes("SWAP")
        ? allowed.includes("DISCARD")
          ? "Click one of your slots to swap the card into it, or throw it away."
          : "Click one of your slots to swap the card into it, or put it back and skip your turn."
        : `${turnOf} is choosing where to put a card.`;
    case "AWAITING_POWER":
      return allowed.includes("USE_POWER")
        ? powerPrompt(view, kingPick)
        : `${turnOf} is using a power.`;
    case "STACK_WINDOW":
      return stackPrompt(view, me, names);
    case "ROUND_OVER":
      return "The round is over.";
    case "GAME_OVER":
      return "The game is over.";
    default:
      return me ? "" : "";
  }
}

/** R-STACK-08: stack time comes first; if a power is owed, say that it unlocks afterwards. */
function stackPrompt(view: PlayerView, me: string, names: Record<string, string>): string {
  const stack = view.allowedActions.includes("STACK")
    ? "If one of your cards has the same rank as the top discard, press Stack under it. A wrong guess gives you a penalty card."
    : "";
  const power = view.pendingPower;
  // D-071: after a Jack the card stays visible a moment, and nobody can stack.
  if (view.stackWindow && !view.stackWindow.stackable) {
    return view.currentPlayerId === me
      ? "Look time: remember the card. It is hidden when this ends."
      : `${names[view.currentPlayerId] ?? view.currentPlayerId} is looking at a card.`;
  }
  if (!power) return `Stack time. ${stack}`.trim();
  const rank = rankText(power.rank);
  const who =
    power.playerId === me
      ? `You can use your ${rank} when it ends.`
      : `${names[power.playerId] ?? power.playerId} can use their ${rank} when it ends.`;
  return `Stack time first. ${who} ${stack}`.trim();
}

function powerPrompt(view: PlayerView, kingPick: number | null): string {
  switch (view.pendingPower?.rank) {
    case "QUEEN":
      return "Queen: click one of your own slots to look at it.";
    case "JACK":
      return "Jack: click an opponent's slot to look at it.";
    case "ACE":
      return view.pendingPower.viewedPlayerId === null
        ? "Ace: click an opponent's slot to look at it, then you may swap it with one of yours."
        : "Ace: click one of your own slots to swap it with the card you saw, or skip.";
    case "KING":
      return kingPick === null
        ? "King: first click one of your own slots, then an opponent's slot to swap them blind."
        : `King: swapping your slot ${kingPick}. Now click an opponent's slot.`;
    default:
      return "Use the power or skip it.";
  }
}
