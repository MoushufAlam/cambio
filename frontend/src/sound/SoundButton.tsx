"use client";

import { useSyncExternalStore } from "react";
import { DEFAULT_SOUND, readSound, saveSound, subscribeSound } from "./settings";

export const useSound = () => useSyncExternalStore(subscribeSound, readSound, () => DEFAULT_SOUND);

/** One click mutes or unmutes. */
export function SoundButton() {
  const sound = useSound();
  return (
    <button
      type="button"
      aria-pressed={sound.on}
      aria-label="Sound"
      onClick={() => saveSound({ ...sound, on: !sound.on })}
      className="grid min-h-11 min-w-11 place-items-center rounded-full border-2 border-cream/40 hover:bg-white/10"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5" fill="currentColor">
        <path d="M3 9v6h4l6 5V4L7 9H3z" />
        {sound.on ? (
          <path
            d="M16 8.5a5 5 0 010 7M18.5 6a8.5 8.5 0 010 12"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
          />
        ) : (
          <path
            d="M16 9l6 6M22 9l-6 6"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
          />
        )}
      </svg>
    </button>
  );
}
