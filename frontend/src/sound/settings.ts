// Sound is my own choice, kept in this browser: on or off, and how loud.

export interface SoundSettings {
  on: boolean;
  /** 0 to 1. */
  volume: number;
}

export const DEFAULT_SOUND: SoundSettings = { on: true, volume: 0.7 };

const KEY = "cambio.sound";
const listeners = new Set<() => void>();
let cached: { raw: string | null; value: SoundSettings } = { raw: null, value: DEFAULT_SOUND };

export function readSound(): SoundSettings {
  const raw = window.localStorage.getItem(KEY);
  if (raw === cached.raw) return cached.value;
  let stored: Partial<SoundSettings> = {};
  try {
    stored = (raw ? (JSON.parse(raw) as Partial<SoundSettings>) : {}) ?? {};
  } catch {
    // a damaged entry counts as no choice
  }
  const volume = stored.volume;
  cached = {
    raw,
    value: {
      on: typeof stored.on === "boolean" ? stored.on : DEFAULT_SOUND.on,
      volume:
        typeof volume === "number" && volume >= 0 && volume <= 1 ? volume : DEFAULT_SOUND.volume,
    },
  };
  return cached.value;
}

export function saveSound(value: SoundSettings): void {
  window.localStorage.setItem(KEY, JSON.stringify(value));
  listeners.forEach((listener) => listener());
}

export function subscribeSound(listener: () => void): () => void {
  listeners.add(listener);
  window.addEventListener("storage", listener);
  return () => {
    listeners.delete(listener);
    window.removeEventListener("storage", listener);
  };
}
