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

export const TABLES = {
  green: { name: "Green", from: "#1f7a57", to: "#0f3f2e", rim: "#6b4423" },
  blue: { name: "Blue", from: "#2563a8", to: "#0e2a4d", rim: "#3d2b1f" },
  red: { name: "Red", from: "#a8323e", to: "#4a0f18", rim: "#2b1a10" },
  purple: { name: "Purple", from: "#5b3fa6", to: "#231347", rim: "#d4af37" },
  night: { name: "Midnight", from: "#2b2f45", to: "#0c0e18", rim: "#4cc9ff" },
  wood: { name: "Wood", from: "#a8713f", to: "#5d3a1c", rim: "#3a2412" },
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
