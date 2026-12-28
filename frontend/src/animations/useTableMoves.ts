"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { GameEvent, PlayerView } from "@/types/game";
import type { Box, Flight } from "./FlightLayer";
import { planDeal, planMoves, type Move } from "./plan";
import { DEAL_LIMIT, MOVEMENTS, type Movement } from "./timing";

/** No movement for people who asked their system for less, or while nobody is looking at the tab. */
const quiet = () =>
  document.hidden || window.matchMedia?.("(prefers-reduced-motion: reduce)").matches === true;

/**
 * Plays the moves on top of a table whose real state is already shown. Places are found by their
 * data-anchor inside this table only, so several tables on one page (the sandbox) do not mix up.
 */
export function useTableMoves(view: PlayerView, events: GameEvent[], movement: Movement) {
  const root = useRef<HTMLDivElement>(null);
  const [flights, setFlights] = useState<Flight[]>([]);
  const [banner, setBanner] = useState<string | null>(null);
  const seen = useRef<GameEvent | undefined>(events[events.length - 1]);
  const dealt = useRef(0);
  const nextId = useRef(0);
  const timers = useRef(new Set<ReturnType<typeof setTimeout>>());
  const feel = useRef(movement);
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
      const box = (element: HTMLElement): Box => {
        // The card picture inside, if there is one: a hand or a pile is bigger than its card.
        const card = element.querySelector<HTMLElement>("[data-picture]") ?? element;
        const r = card.getBoundingClientRect();
        return { x: r.left - base.left, y: r.top - base.top, width: r.width || 40 };
      };
      const started: Flight[] = [];
      for (const move of moves) {
        if (move.kind === "banner") {
          setBanner(move.playerId);
          later(() => setBanner(null), 2200);
        } else if (move.kind === "fly") {
          const from = find(move.from);
          const to = find(move.to);
          if (!from || !to) continue;
          const toBox = box(to);
          // A hand is a wide target: fly to its middle at the size of a card.
          const fromBox = box(from);
          if (move.from.startsWith("hand-")) fromBox.width = Math.min(fromBox.width, 52);
          if (move.to.startsWith("hand-")) toBox.width = Math.min(toBox.width, 52);
          started.push({
            id: ++nextId.current,
            from: fromBox,
            to: toBox,
            card: move.card,
            wait: move.wait,
          });
          // The card waiting at the destination stays unseen until the flying one lands on it.
          const landing = to.querySelector<HTMLElement>("[data-picture]");
          const ms = (move.wait + MOVEMENTS[feel.current].flight * 0.85) * 1000;
          if (move.to.startsWith("slot-"))
            landing?.animate?.([{ opacity: 0 }, { opacity: 0 }], { duration: ms });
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

  // New public events since the last look. The matching view arrives just after them, so wait a moment.
  useEffect(() => {
    const from = seen.current ? events.lastIndexOf(seen.current) + 1 : 0;
    const fresh = events.slice(from);
    if (fresh.length === 0) return;
    seen.current = events[events.length - 1];
    later(() => play(planMoves(fresh)), 80);
  }, [events, play, later]);

  // A new round is dealt when its peek begins (the page may have opened only now, after the event).
  useEffect(() => {
    if (view.phase !== "PEEK" || dealt.current === view.round) return;
    dealt.current = view.round;
    const seats = view.seats;
    later(() => play(planDeal(seats, MOVEMENTS[feel.current].stagger, DEAL_LIMIT)), 30);
  }, [view.phase, view.round, view.seats, play, later]);

  useEffect(() => {
    const pending = timers.current;
    return () => pending.forEach(clearTimeout);
  }, []);

  const done = useCallback(
    (id: number) => setFlights((current) => current.filter((f) => f.id !== id)),
    [],
  );
  return { root, flights, banner, done };
}
