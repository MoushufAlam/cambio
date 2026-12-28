// How my own screen looks (D-061). Each player chooses for themselves; it is kept in this browser and is
// never sent to the server, so it cannot affect anyone else or the game.

export const CARD_STYLES = {
  candy: "Candy",
  neon: "Neon",
  sticker: "Sticker",
  classic: "Classic",
  vintage: "Vintage",
  gold: "Black gold",
  pixel: "Pixel",
  pastel: "Pastel",
} as const;

// "pattern" picks the decoration drawn over the two colours (globals.css).
export const TABLES = {
  green: { name: "Green", from: "#23865f", to: "#0b3527", rim: "#7a4a24", pattern: "felt" },
  blue: { name: "Blue", from: "#2b6fbd", to: "#0b2243", rim: "#4a3020", pattern: "felt" },
  red: { name: "Red", from: "#b53644", to: "#3f0b14", rim: "#33200f", pattern: "felt" },
  purple: { name: "Purple", from: "#6a4bbd", to: "#1d0f3d", rim: "#b8902c", pattern: "felt" },
  night: { name: "Midnight", from: "#333a5a", to: "#0a0c15", rim: "#3a3f55", pattern: "felt" },
  wood: { name: "Wood", from: "#b67c46", to: "#4f2f15", rim: "#2f1c0e", pattern: "wood" },
  arcade: { name: "Arcade", from: "#24124a", to: "#07030f", rim: "#19c8ff", pattern: "arcade" },
  party: { name: "Party", from: "#ff7ab8", to: "#6a2f9e", rim: "#ffd166", pattern: "party" },
  galaxy: { name: "Galaxy", from: "#3b2a7a", to: "#05030f", rim: "#8f7bff", pattern: "galaxy" },
} as const;

export type CardStyle = keyof typeof CARD_STYLES;
export type TableColour = keyof typeof TABLES;

export interface Look {
  cards: CardStyle;
  /** "match" uses the back that belongs to the card style. */
  back: CardStyle | "match";
  table: TableColour;
}

export const DEFAULT_LOOK: Look = { cards: "candy", back: "match", table: "green" };

const KEY = "cambio.look";
const listeners = new Set<() => void>();
let cached: { raw: string | null; look: Look } = { raw: null, look: DEFAULT_LOOK };

const has = (object: object, key: unknown) => typeof key === "string" && Object.hasOwn(object, key);

/** The stored look; anything missing or unknown falls back to the default. */
export function readLook(): Look {
  const raw = window.localStorage.getItem(KEY);
  if (raw === cached.raw) return cached.look;
  let value: Partial<Look> = {};
  try {
    value = (raw ? (JSON.parse(raw) as Partial<Look>) : {}) ?? {};
  } catch {
    // a damaged entry counts as no choice
  }
  cached = {
    raw,
    look: {
      cards: has(CARD_STYLES, value.cards) ? value.cards! : DEFAULT_LOOK.cards,
      back:
        value.back === "match" || has(CARD_STYLES, value.back) ? value.back! : DEFAULT_LOOK.back,
      table: has(TABLES, value.table) ? value.table! : DEFAULT_LOOK.table,
    },
  };
  return cached.look;
}

export function saveLook(look: Look): void {
  window.localStorage.setItem(KEY, JSON.stringify(look));
  listeners.forEach((listener) => listener());
}

export function subscribeLook(listener: () => void): () => void {
  listeners.add(listener);
  window.addEventListener("storage", listener);
  return () => {
    listeners.delete(listener);
    window.removeEventListener("storage", listener);
  };
}
