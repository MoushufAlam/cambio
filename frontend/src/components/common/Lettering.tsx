import type { ReactNode } from "react";

// Game-logo lettering: chunky letters, outlines around the whole word, depth below, a shine on top.

export const INK = "#1b1020";
export const CREAM = "#fff7e6";
export const SPADE =
  "M0-12C6-5 12-1 12 4a6 6 0 0 1-10 4l3 7h-10l3-7a6 6 0 0 1-10-4C-12-1-6-5 0-12z";

/** One letter's place: its centre, baseline and tilt. A missing char leaves room for a drawing. */
export interface Spot {
  char: string;
  x: number;
  y: number;
  turn?: number;
  size?: number;
}

interface Style {
  font: string;
  size: number;
  /** Two or three colours, top to bottom. */
  fill: string[];
  /** Outlines from the outside in: colour and how far each reaches beyond the letter. */
  rings: [string, number][];
  depth: number;
  side: string;
  shine?: boolean;
}

function Glyph({
  spot,
  font,
  size,
  fill,
  stroke,
  width = 0,
  dx = 0,
  dy = 0,
  clip,
}: {
  spot: Spot;
  font: string;
  size: number;
  fill: string;
  stroke?: string;
  width?: number;
  dx?: number;
  dy?: number;
  clip?: string;
}) {
  return (
    <g transform={`translate(${spot.x + dx} ${spot.y + dy}) rotate(${spot.turn ?? 0})`}>
      <text
        textAnchor="middle"
        fontSize={spot.size ?? size}
        fill={fill}
        stroke={stroke}
        strokeWidth={width}
        strokeLinejoin="round"
        clipPath={clip}
        style={{ fontFamily: `var(${font})` }}
      >
        {spot.char}
      </text>
    </g>
  );
}

/** The whole word layer by layer, so the outlines merge into one solid shape like a sticker. */
export function Lettering({ id, spots, style }: { id: string; spots: Spot[]; style: Style }) {
  const { font, size, fill, rings, depth, side, shine = true } = style;
  const base = { font, size };
  const steps = Array.from({ length: depth }, (_, i) => depth - i);
  const outer = rings[0];
  return (
    <>
      <defs>
        <linearGradient id={`${id}-fill`} x1="0" y1="0" x2="0" y2="1">
          {fill.map((c, i) => (
            <stop key={c + i} offset={i / Math.max(1, fill.length - 1)} stopColor={c} />
          ))}
        </linearGradient>
        <clipPath id={`${id}-top`}>
          <rect x={-200} y={-size} width={400} height={size * 0.6} />
        </clipPath>
      </defs>
      {outer &&
        steps.map((d) =>
          spots.map((s, i) => (
            <Glyph
              key={`${d}-${i}`}
              {...base}
              spot={s}
              dy={d}
              dx={d * 0.35}
              fill={side}
              stroke={side}
              width={outer[1] * 2}
            />
          )),
        )}
      {rings.map(([colour, reach]) =>
        spots.map((s, i) => (
          <Glyph
            key={`${colour}-${i}`}
            {...base}
            spot={s}
            fill={colour}
            stroke={colour}
            width={reach * 2}
          />
        )),
      )}
      {spots.map((s, i) => (
        <g key={i}>
          <Glyph {...base} spot={s} fill={`url(#${id}-fill)`} />
          {shine && (
            <g opacity={0.35}>
              <Glyph {...base} spot={s} fill="white" clip={`url(#${id}-top)`} />
            </g>
          )}
        </g>
      ))}
    </>
  );
}

/** A playing card with depth, for standing in for a letter. */
export function Card({
  x,
  y,
  turn = 0,
  w = 66,
  h = 94,
  face = CREAM,
  children,
}: {
  x: number;
  y: number;
  turn?: number;
  w?: number;
  h?: number;
  face?: string;
  children?: ReactNode;
}) {
  return (
    <g transform={`translate(${x} ${y}) rotate(${turn})`}>
      <rect x={-w / 2 - 6} y={-h / 2 + 2} width={w + 12} height={h + 12} rx={14} fill={INK} />
      <rect x={-w / 2 - 6} y={-h / 2 - 6} width={w + 12} height={h + 12} rx={14} fill={INK} />
      <rect x={-w / 2} y={-h / 2} width={w} height={h} rx={9} fill={face} />
      {children}
    </g>
  );
}
