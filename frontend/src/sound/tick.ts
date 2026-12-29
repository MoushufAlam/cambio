import type { PlayerView } from "@/types/game";
import type { SoundName } from "./cues";

/** Long waits (a turn) tick only at the end; short ones tick all the way. */
export const TICK_FROM = 10;
/** The last seconds sound sharper. */
export const HURRY_FROM = 3;

/**
 * The clock sound for this second, or null. Stack time and the peek concern everyone; a turn or a power only
 * the player the table is waiting for, or eight people would hear a clock all game.
 */
export function tickFor(
  view: PlayerView,
  me: string,
  secondsLeft: number | null,
): SoundName | null {
  if (secondsLeft === null || secondsLeft < 1 || secondsLeft > TICK_FROM) return null;
  const everyone = view.stackWindow !== null || view.phase === "PEEK";
  const mine =
    view.currentPlayerId === me &&
    ["TURN_START", "AWAITING_PLACEMENT", "AWAITING_POWER"].includes(view.phase);
  if (!everyone && !mine) return null;
  return secondsLeft <= HURRY_FROM ? "hurry" : "tick";
}
