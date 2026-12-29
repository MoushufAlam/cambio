"use client";

import { useEffect, useState } from "react";
import type { GameEvent } from "@/types/game";

const SHOWN_MS = 4000;

/** Tells the table that somebody looked away while a card was showing. It states what happened, no more. */
export function LeftNotice({ news, name }: { news: GameEvent[]; name: (id: string) => string }) {
  // What was already there when the table appeared is old news.
  const [seen, setSeen] = useState(news);
  const [who, setWho] = useState<string | null>(null);
  if (news !== seen) {
    setSeen(news);
    const left = news.find((e) => e.type === "SCREEN_LEFT");
    if (left) setWho(left.data.playerId);
  }

  useEffect(() => {
    if (who === null) return;
    const timer = setTimeout(() => setWho(null), SHOWN_MS);
    return () => clearTimeout(timer);
  }, [who, seen]);

  return (
    <div aria-live="polite" className="pointer-events-none absolute inset-x-0 top-2 z-30 text-center">
      {who && (
        <span className="rounded-full bg-cream px-4 py-2 text-sm font-bold text-ink shadow-card">
          {name(who)} left the screen during a reveal
        </span>
      )}
    </div>
  );
}
