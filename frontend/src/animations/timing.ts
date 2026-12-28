// How the three movement styles feel (D-061). Every duration is in seconds, and all of them live here so the
// feel can be tuned in one place. Animation is decoration: the game never waits for it.

export const MOVEMENTS = {
  bouncy: { name: "Bouncy", flight: 0.55, bounce: 0.38, stagger: 0.07, lift: 46, squash: 1.12 },
  snappy: { name: "Snappy", flight: 0.28, bounce: 0.12, stagger: 0.035, lift: 24, squash: 1.04 },
  calm: { name: "Calm", flight: 0.5, bounce: 0, stagger: 0.055, lift: 8, squash: 1 },
} as const;

export type Movement = keyof typeof MOVEMENTS;

/** A whole deal is never longer than this, however many players: the peek is already running (R-PEEK-02). */
export const DEAL_LIMIT = 0.9;

/** More events than this at once means the page was away (a reconnect): show the result, skip the show. */
export const FAST_FORWARD_AFTER = 10;
