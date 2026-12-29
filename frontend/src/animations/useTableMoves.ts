"use client";

import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import type { GameEvent, PlayerView } from "@/types/game";
import type { Box, Flight } from "./FlightLayer";
import { planDeal, planMoves, type Move } from "./plan";
import { DEAL_LIMIT, MOVEMENTS, type Movement } from "./timing";

/** No movement for people who asked their system for less, or while nobody is looking at the tab. */
const quiet = () =>
  document.hidden || window.matchMedia?.("(prefers-reduced-motion: reduce)").matches === true;

/** A place's card: the picture inside it if there is one, because a pile is bigger than its card. */
function measure(element: HTMLElement, base: DOMRect): Box {
  const r = (
    element.querySelector<HTMLElement>("[data-picture]") ?? element
  ).getBoundingClientRect();
  return { x: r.left - base.left, y: r.top - base.top, width: r.width || 40 };
}

/**
 * Plays the moves on top of a table whose real state is already shown. Places are found by their
 * data-anchor inside this table only, so several tables on one page (the sandbox) do not mix up.
 */
export function useTableMoves(view: PlayerView, news: GameEvent[], movement: Movement) {
  const root = useRef<HTMLDivElement>(null);
  const [flights, setFlights] = useState<Flight[]>([]);
  const [banner, setBanner] = useState<{ playerId: string; about: "cambio" | "out" } | null>(null);
  // Whatever came with the view on screen when the table appeared has already happened.
  const played = useRef(news);
  // The cards kept unseen until the flying copy lands, by flight.
  const hidden = useRef(new Map<number, Animation>());
  const dealt = useRef(0);
  const nextId = useRef(0);
  const timers = useRef(new Set<ReturnType<typeof setTimeout>>());
  const feel = useRef(movement);
  // Where every place was last seen: a held card's spot is gone by the time the news of the move arrives.
  const places = useRef(new Map<string, Box>());
  useLayoutEffect(() => {
    const table = root.current;
    if (!table) return;
    const base = table.getBoundingClientRect();
    for (const element of table.querySelectorAll<HTMLElement>("[data-anchor]")) {
      places.current.set(element.dataset.anchor!, measure(element, base));
    }
  });
  useEffect(() => {
    feel.current = movement;
  }, [movement]);

  const later = useCallback((run: () => void, ms: number) => {
    const timer = setTimeout(() => {
      timers.current.delete(timer);
      run();
    }, ms);
    timers.current.add(timer);
  }, []);

  const play = useCallback(
    (moves: Move[]) => {
      const table = root.current;
      if (!table || moves.length === 0 || quiet()) return;
      const find = (anchor: string) =>
        table.querySelector<HTMLElement>(`[data-anchor="${anchor}"]`);
      const base = table.getBoundingClientRect();
      const place = (anchor: string): Box | null => {
        const element = find(anchor);
        if (element) return measure(element, base);
        const seen = places.current.get(anchor);
        if (seen) return seen;
        // A holding spot nobody has seen yet: start from the middle of that hand.
        const hand = anchor.startsWith("held-") ? find(anchor.replace("held-", "hand-")) : null;
        if (!hand) return null;
        const r = hand.getBoundingClientRect();
        return { x: r.left - base.left + r.width / 2 - 24, y: r.top - base.top, width: 48 };
      };
      const started: Flight[] = [];
      for (const move of moves) {
        if (move.kind === "banner") {
          setBanner({ playerId: move.playerId, about: move.about });
          later(() => setBanner(null), 2200);
        } else if (move.kind === "fly") {
          const from = place(move.from);
          const to = place(move.to);
          if (!from || !to) continue;
          started.push({ id: ++nextId.current, from, to, card: move.card, wait: move.wait });
          // The card waiting at the destination stays unseen until the flying one lands on it.
          const target = find(move.to);
          const landing = move.to.startsWith("slot-")
            ? target?.querySelector<HTMLElement>("[data-picture]")
            : move.to === "deck"
              ? null
              : target;
          // Held unseen until the flying copy is gone (see done below), so the two are never on screen together.
          const cover = landing?.animate?.([{ opacity: 0 }, { opacity: 0 }], {
            duration: 1,
            fill: "forwards",
          });
          if (cover) hidden.current.set(started[started.length - 1].id, cover);
        } else {
          const at = find(move.at);
          at?.animate?.(
            move.kind === "shake"
              ? [0, -9, 8, -7, 5, -3, 0].map((x) => ({ transform: `translateX(${x}px)` }))
              : [
                  { transform: "scale(1)", filter: "drop-shadow(0 0 0 #ffc83d)" },
                  { transform: "scale(1.28)", filter: "drop-shadow(0 0 10px #ffc83d)" },
                  { transform: "scale(1)", filter: "drop-shadow(0 0 0 #ffc83d)" },
                ],
            { duration: move.kind === "shake" ? 450 : 900, delay: move.wait * 1000 },
          );
        }
      }
      if (started.length > 0) setFlights((current) => [...current, ...started]);
    },
    [later],
  );

  // Events arrive inside the view they led to, and are played before the browser paints it: otherwise the card
  // is seen at its new place first, and only then flies there (B-0011).
  useLayoutEffect(() => {
    if (played.current === news) return;
    played.current = news;
    play(planMoves(news, view.seats));
  }, [news, view.seats, play]);

  // A new round is dealt when its peek begins (the page may have opened only now, after the event).
  useLayoutEffect(() => {
    if (view.phase !== "PEEK" || dealt.current === view.round) return;
    dealt.current = view.round;
    play(planDeal(view.seats, MOVEMENTS[feel.current].stagger, DEAL_LIMIT));
  }, [view.phase, view.round, view.seats, play]);

  useEffect(() => {
    const pending = timers.current;
    return () => pending.forEach(clearTimeout);
  }, []);

  const done = useCallback((id: number) => {
    // The real card shows in the same moment the flying one is taken away.
    hidden.current.get(id)?.cancel();
    hidden.current.delete(id);
    setFlights((current) => current.filter((f) => f.id !== id));
  }, []);
  return { root, flights, banner, done };
}
