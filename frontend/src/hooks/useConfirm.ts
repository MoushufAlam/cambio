"use client";

import { useEffect, useState } from "react";

/**
 * A two-step button: the first click asks "sure?", a second click within a few seconds does it. Stops a
 * mis-click from removing a friend or leaving a game.
 */
export function useConfirm(action: () => void, windowMs = 3000) {
  const [asking, setAsking] = useState(false);
  useEffect(() => {
    if (!asking) return;
    const id = setTimeout(() => setAsking(false), windowMs);
    return () => clearTimeout(id);
  }, [asking, windowMs]);
  return {
    asking,
    click() {
      if (asking) {
        setAsking(false);
        action();
      } else {
        setAsking(true);
      }
    },
  };
}
