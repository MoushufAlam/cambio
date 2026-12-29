"use client";

import { useEffect, useEffectEvent } from "react";

/**
 * R-PEEK-04: calls `onLeft` when the player looks away while a card is showing: another tab or window, leaving
 * full screen, or the PrintScreen key where the browser reports it. A page cannot stop screenshots (R-SEC-06).
 */
export function useScreenGuard(showing: boolean, onLeft: () => void) {
  const left = useEffectEvent(onLeft);

  useEffect(() => {
    if (!showing) return;
    // A refresh also "hides" the page, but that is not looking away: the card comes back (R-ROOM-04).
    let unloading = false;
    const unload = () => {
      unloading = true;
    };
    const hidden = () => !unloading && document.visibilityState === "hidden" && left();
    const blurred = () => !unloading && left();
    const fullscreen = () => !document.fullscreenElement && left();
    const key = (e: KeyboardEvent) => e.key === "PrintScreen" && left();
    window.addEventListener("beforeunload", unload);
    window.addEventListener("pagehide", unload);
    document.addEventListener("visibilitychange", hidden);
    document.addEventListener("fullscreenchange", fullscreen);
    window.addEventListener("blur", blurred);
    window.addEventListener("keydown", key);
    window.addEventListener("keyup", key);
    return () => {
      window.removeEventListener("beforeunload", unload);
      window.removeEventListener("pagehide", unload);
      document.removeEventListener("visibilitychange", hidden);
      document.removeEventListener("fullscreenchange", fullscreen);
      window.removeEventListener("blur", blurred);
      window.removeEventListener("keydown", key);
      window.removeEventListener("keyup", key);
    };
  }, [showing]);
}
