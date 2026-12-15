import type { Middleware } from "@reduxjs/toolkit";
import { revealsExpired } from "./gameSlice";
import type { RootState } from "./rootReducer";

/**
 * Deletes seen cards from the store when their time is up (CLAUDE.md section 5, R-POWER-10): after every
 * change it sets one timer for the earliest expiry. Time is the server's, corrected by the clock offset.
 */
export const revealSweeper: Middleware<object, RootState> = (store) => {
  let timer: ReturnType<typeof setTimeout> | null = null;
  return (next) => (action) => {
    const result = next(action);
    const { view, clockOffsetMs } = store.getState().game;
    if (timer) clearTimeout(timer);
    timer = null;
    const reveals = view?.view.reveals ?? [];
    if (reveals.length > 0) {
      const first = Math.min(...reveals.map((r) => r.expiresAtEpochMs));
      const wait = Math.max(0, first - (Date.now() + clockOffsetMs)) + 20;
      timer = setTimeout(() => {
        timer = null;
        store.dispatch(revealsExpired(Date.now() + store.getState().game.clockOffsetMs));
      }, wait);
    }
    return result;
  };
};
