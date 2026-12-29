"use client";

import { useEffect, useRef } from "react";
import { DEAL_LIMIT } from "@/animations/timing";
import type { GameEvent, PlayerView } from "@/types/game";
import { cuesFor, dealCues } from "./cues";
import { playCues, wakeSoundOnFirstTouch } from "./synth";

/** Plays the sounds of what just happened on this table. Sound is decoration: the game never waits for it. */
export function useTableSounds(view: PlayerView, news: GameEvent[], me: string) {
  // What came with the view on screen when the table appeared has already happened.
  const heard = useRef(news);
  const dealt = useRef(0);

  useEffect(wakeSoundOnFirstTouch, []);

  useEffect(() => {
    if (heard.current === news) return;
    heard.current = news;
    playCues(cuesFor(news, me, view.seats));
  }, [news, me, view.seats]);

  useEffect(() => {
    if (view.phase !== "PEEK" || dealt.current === view.round) return;
    dealt.current = view.round;
    const cards = view.seats.reduce((sum, seat) => sum + seat.slots.length, 0);
    playCues(dealCues(cards, DEAL_LIMIT));
  }, [view.phase, view.round, view.seats]);
}
