"use client";

import { useEffect, useRef } from "react";
import type { PlayerView } from "@/types/game";
import { playCues } from "./synth";
import { tickFor } from "./tick";

/** One tick for each second that goes by on a wait that concerns me. */
export function useTickSound(view: PlayerView, me: string, secondsLeft: number | null) {
  const last = useRef("");
  const name = tickFor(view, me, secondsLeft);
  const beat = `${view.stackWindow?.id ?? view.phase}:${view.currentPlayerId}:${secondsLeft}`;

  useEffect(() => {
    if (!name || last.current === beat) return;
    last.current = beat;
    playCues([{ name, wait: 0 }]);
  }, [name, beat]);
}
