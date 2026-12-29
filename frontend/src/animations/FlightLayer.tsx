"use client";

import { animate } from "motion";
import { useLayoutEffect, useRef } from "react";
import { PlayingCard } from "@/components/card/PlayingCard";
import type { CardView } from "@/types/game";
import { MOVEMENTS, type Movement } from "./timing";

export interface Box {
  x: number;
  y: number;
  width: number;
}

export interface Flight {
  id: number;
  from: Box;
  to: Box;
  card: CardView | null;
  wait: number;
}

/** A card in the air: a copy that flies over the table and vanishes. The real cards are already in place. */
function Flying({
  flight,
  movement,
  onDone,
}: {
  flight: Flight;
  movement: Movement;
  onDone: (id: number) => void;
}) {
  const node = useRef<HTMLSpanElement>(null);
  // Before the browser paints, so the card in the air is there in the very frame the real one is covered.
  useLayoutEffect(() => {
    const element = node.current;
    if (!element || typeof element.animate !== "function") {
      onDone(flight.id);
      return;
    }
    const { from, to, wait } = flight;
    const feel = MOVEMENTS[movement];
    const scale = to.width / from.width;
    const controls = animate(
      element,
      {
        x: [from.x, (from.x + to.x) / 2, to.x],
        y: [from.y, Math.min(from.y, to.y) - feel.lift, to.y],
        scale: [1, ((1 + scale) / 2) * feel.squash, scale],
        rotate: [0, feel.bounce > 0.2 ? 9 : 2, 0],
        opacity: [1, 1, 1],
      },
      { duration: feel.flight, delay: wait, ease: [0.3, 0.7, 0.3, 1 + feel.bounce] },
    );
    // A timer removes it even if the browser never finishes the animation (a hidden tab).
    const done = setTimeout(() => onDone(flight.id), (wait + feel.flight) * 1000 + 40);
    return () => {
      clearTimeout(done);
      controls.stop();
    };
  }, [flight, movement, onDone]);

  return (
    <span
      ref={node}
      className="absolute top-0 left-0 block origin-top-left"
      style={
        {
          "--card-w": `${flight.from.width}px`,
          // At its starting point at once; a card still waiting its turn (a deal) is not shown yet.
          transform: `translate(${flight.from.x}px, ${flight.from.y}px)`,
          opacity: flight.wait > 0 ? 0 : 1,
        } as React.CSSProperties
      }
    >
      <PlayingCard card={flight.card} />
    </span>
  );
}

/** Lies over the table, takes no clicks, and holds whatever is flying right now. */
export function FlightLayer({
  flights,
  movement,
  onDone,
}: {
  flights: Flight[];
  movement: Movement;
  onDone: (id: number) => void;
}) {
  return (
    <div
      aria-hidden="true"
      data-testid="flights"
      className="pointer-events-none absolute inset-0 z-40"
    >
      {flights.map((flight) => (
        <Flying key={flight.id} flight={flight} movement={movement} onDone={onDone} />
      ))}
    </div>
  );
}
