/**
 * R-ROOM-07: the game is for laptops and tablets. Phone-size screens are asked to use something bigger.
 * A courtesy, not security: anyone can bypass it, and that is accepted.
 */

/** Narrowest screen side that still counts as a tablet or a laptop window, in CSS pixels. */
export const MIN_SIDE = 700;

export interface Screen {
  width: number;
  height: number;
  /** True for touch-first devices (phones, tablets). */
  coarsePointer: boolean;
}

export type DeviceVerdict = "ok" | "too-small";

/**
 * A touch device is judged by its shorter side, so a phone turned sideways is still a phone.
 * A mouse device (a laptop window) is judged by the window width.
 */
export function deviceVerdict({ width, height, coarsePointer }: Screen): DeviceVerdict {
  const side = coarsePointer ? Math.min(width, height) : width;
  return side >= MIN_SIDE ? "ok" : "too-small";
}
