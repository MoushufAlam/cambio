"use client";

import { useSyncExternalStore } from "react";

const subscribe = (changed: () => void) => {
  document.addEventListener("fullscreenchange", changed);
  return () => document.removeEventListener("fullscreenchange", changed);
};

/** Optional full screen. Not forced: it is unreliable on tablets. Hidden where the browser has none. */
export function FullScreenButton() {
  const can = useSyncExternalStore(
    subscribe,
    () => !!document.fullscreenEnabled,
    () => false,
  );
  const on = useSyncExternalStore(
    subscribe,
    () => !!document.fullscreenElement,
    () => false,
  );
  if (!can) return null;
  return (
    <button
      type="button"
      onClick={() =>
        void (on ? document.exitFullscreen() : document.documentElement.requestFullscreen())
      }
      className="h-11 rounded-full border border-cream/30 px-4 text-sm font-bold"
    >
      {on ? "Exit full screen" : "Full screen"}
    </button>
  );
}
