"use client";

import { useState, type CSSProperties } from "react";

/**
 * Stack time (or the look after a Jack) running out: a ring that empties around the seconds left. The server
 * owns the time (R-STACK-07); this only draws it. Give it a new key for each window so it starts full.
 */
export function TimeRing({
  msLeft,
  seconds,
  look,
}: {
  /** What was left when this window first appeared here. */
  msLeft: number;
  seconds: number;
  /** The look after a Jack, where nobody can stack. */
  look?: boolean;
}) {
  // Fixed at the start: the style sheet then drains it smoothly without further updates.
  const [duration] = useState(() => Math.max(0, msLeft));
  return (
    <span className="time-ring" data-look={look || undefined}>
      <svg viewBox="0 0 44 44" aria-hidden="true">
        <circle cx="22" cy="22" r="19" className="time-ring-track" />
        <circle
          cx="22"
          cy="22"
          r="19"
          pathLength="100"
          className="time-ring-left"
          style={{ "--ring-time": `${duration}ms` } as CSSProperties}
        />
      </svg>
      <span data-testid="wait-seconds">{seconds} s</span>
    </span>
  );
}
