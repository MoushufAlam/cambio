import type { CardStyle } from "@/lib/look";
import { GLYPHS } from "./glyphs";

// Card faces and backs, all drawn by us in a 100 by 140 box (D-060). Classic faces are the one exception:
// they come from CardMeister (D-062) and are drawn by PlayingCard, not here.

type Suit = "SPADES" | "HEARTS" | "DIAMONDS" | "CLUBS";

const SUIT_PATHS: Record<Suit, string> = {
  SPADES:
    "M50 8C40 28 12 38 12 60c0 18 20 24 32 12-1 10-5 16-10 20h32c-5-4-9-10-10-20 12 12 32 6 32-12C88 38 60 28 50 8Z",
  HEARTS: "M50 90C30 74 8 58 8 36 8 12 40 8 50 30 60 8 92 12 92 36c0 22-22 38-42 54Z",
  DIAMONDS: "M50 6 86 50 50 94 14 50Z",
  CLUBS:
    "M50 8a20 20 0 0 1 17 30 20 20 0 1 1-12 34c1 10 5 16 9 20H36c4-4 8-10 9-20a20 20 0 1 1-12-34A20 20 0 0 1 50 8Z",
};

interface Palette {
  colours: Record<Suit, string>;
  background: (colour: string) => string;
  border: (colour: string) => string;
  radius: number;
  borderWidth: number;
  /** The colour of the big rank and the suit marks. */
  mark: (colour: string) => string;
  outline?: string;
  skin: string;
  ink: (colour: string) => string;
  hat: (colour: string) => string;
  /** Neon draws the big suit as a glowing line instead of a filled shape. */
  hollow?: boolean;
}

const same = (value: string) => () => value;
const itself = (colour: string) => colour;

const PALETTES: Record<Exclude<CardStyle, "classic">, Palette> = {
  candy: {
    colours: { HEARTS: "#ff5d8f", DIAMONDS: "#ff9f1c", CLUBS: "#12b886", SPADES: "#7b5cff" },
    background: itself,
    border: same("#1d1630"),
    radius: 16,
    borderWidth: 4,
    mark: same("#fff"),
    outline: "#1d1630",
    skin: "#fff3d6",
    ink: same("#1d1630"),
    hat: same("#fff"),
  },
  neon: {
    colours: { HEARTS: "#ff4fa3", DIAMONDS: "#ffb000", CLUBS: "#2df5a8", SPADES: "#4cc9ff" },
    background: same("#171033"),
    border: itself,
    radius: 14,
    borderWidth: 4,
    mark: itself,
    skin: "#171033",
    ink: itself,
    hat: same("#171033"),
    hollow: true,
  },
  sticker: {
    colours: { HEARTS: "#e8334a", DIAMONDS: "#f77f00", CLUBS: "#0b8a6a", SPADES: "#2b2d8f" },
    background: same("#fff4cf"),
    border: same("#141414"),
    radius: 10,
    borderWidth: 6,
    mark: itself,
    outline: "#141414",
    skin: "#ffe8c2",
    ink: same("#141414"),
    hat: itself,
  },
  vintage: {
    colours: { HEARTS: "#a63a2b", DIAMONDS: "#a63a2b", CLUBS: "#33413a", SPADES: "#33413a" },
    background: same("#f1e4c3"),
    border: same("#8a6d3b"),
    radius: 9,
    borderWidth: 3,
    mark: itself,
    skin: "#efd2a8",
    ink: same("#3b2f22"),
    hat: same("#b08d57"),
  },
  gold: {
    colours: { HEARTS: "#ff6b6b", DIAMONDS: "#ff6b6b", CLUBS: "#f4d27a", SPADES: "#f4d27a" },
    background: same("#141318"),
    border: same("#d4af37"),
    radius: 12,
    borderWidth: 3,
    mark: itself,
    skin: "#f4d27a",
    ink: same("#141318"),
    hat: same("#ff6b6b"),
  },
  pixel: {
    colours: { HEARTS: "#ff4d6d", DIAMONDS: "#ff9500", CLUBS: "#00a86b", SPADES: "#3d5afe" },
    background: same("#f7f7ff"),
    border: same("#111"),
    radius: 0,
    borderWidth: 7,
    mark: itself,
    skin: "#ffd7a8",
    ink: same("#111"),
    hat: itself,
  },
  pastel: {
    colours: { HEARTS: "#e35d85", DIAMONDS: "#d98a1f", CLUBS: "#2f9e73", SPADES: "#6c5fd6" },
    background: (c) =>
      ({ "#e35d85": "#ffe1ea", "#d98a1f": "#fff0cf", "#2f9e73": "#dcf7e8" })[c] ?? "#e6e3ff",
    border: itself,
    radius: 20,
    borderWidth: 3,
    mark: itself,
    skin: "#fff",
    ink: same("#4a4063"),
    hat: itself,
  },
};

function SuitMark({
  suit,
  x,
  y,
  size,
  fill,
  stroke,
  strokeWidth,
}: {
  suit: Suit;
  x: number;
  y: number;
  size: number;
  fill: string;
  stroke?: string;
  strokeWidth?: number;
}) {
  return (
    <path
      d={SUIT_PATHS[suit]}
      fill={fill}
      stroke={stroke}
      strokeWidth={strokeWidth}
      strokeLinejoin="round"
      transform={`translate(${x} ${y}) scale(${size / 100})`}
    />
  );
}

function Rank({
  rank,
  colour,
  outline,
  square,
}: {
  rank: string;
  colour: string;
  outline?: string;
  square: boolean;
}) {
  const glyph = GLYPHS[rank];
  if (!glyph) return null;
  const line = {
    fill: "none",
    strokeLinecap: square ? "square" : "round",
    strokeLinejoin: square ? "miter" : "round",
  } as const;
  return (
    <g transform={`translate(12 12) scale(${glyph.width > 20 ? 0.82 : 0.95})`}>
      {outline && <path d={glyph.d} {...line} stroke={outline} strokeWidth={10} />}
      <path d={glyph.d} {...line} stroke={colour} strokeWidth={5} />
    </g>
  );
}

/** Our little Jack, Queen and King. */
function Buddy({ rank, skin, ink, hat }: { rank: string; skin: string; ink: string; hat: string }) {
  return (
    <g>
      <circle cx="50" cy="86" r="24" fill={skin} stroke={ink} strokeWidth="3" />
      <circle cx="42" cy="82" r="4" fill={ink} />
      {rank === "JACK" ? (
        <path d="M54 82q5-5 10 0" fill="none" stroke={ink} strokeWidth="3" strokeLinecap="round" />
      ) : (
        <circle cx="59" cy="82" r="4" fill={ink} />
      )}
      {rank === "JACK" && (
        <>
          <path
            d="M42 95q8 8 17-1"
            fill="none"
            stroke={ink}
            strokeWidth="3"
            strokeLinecap="round"
          />
          <path d="M30 66q20-28 40 0Z" fill={hat} stroke={ink} strokeWidth="3" />
          <circle cx="50" cy="49" r="5" fill="#ffd166" stroke={ink} strokeWidth="2.5" />
        </>
      )}
      {rank === "QUEEN" && (
        <>
          <circle cx="50" cy="97" r="4" fill="#ff5d8f" stroke={ink} strokeWidth="2" />
          <path
            d="M30 66l3-18 9 11 8-17 8 17 9-11 3 18Z"
            fill={hat}
            stroke={ink}
            strokeWidth="3"
            strokeLinejoin="round"
          />
        </>
      )}
      {rank === "KING" && (
        <>
          <path d="M34 93q8-8 16 0 8-8 16 0-8 10-16 3-8 7-16-3Z" fill={ink} />
          <path
            d="M27 66V42l13 12 10-16 10 16 13-12v24Z"
            fill="#ffd166"
            stroke={ink}
            strokeWidth="3"
            strokeLinejoin="round"
          />
        </>
      )}
    </g>
  );
}

const frame = (fill: string, stroke: string, radius: number, width: number) => (
  <rect
    x={width / 2}
    y={width / 2}
    width={100 - width}
    height={140 - width}
    rx={radius}
    fill={fill}
    stroke={stroke}
    strokeWidth={width}
  />
);

export function CardFace({
  style,
  rank,
  suit,
}: {
  style: Exclude<CardStyle, "classic">;
  rank: string;
  suit: string;
}) {
  const p = PALETTES[style];
  const kind = suit as Suit;
  const colour = p.colours[kind];
  const mark = p.mark(colour);
  const court = rank === "JACK" || rank === "QUEEN" || rank === "KING";
  return (
    <svg viewBox="0 0 100 140" aria-hidden="true" className="block size-full">
      {frame(p.background(colour), p.border(colour), p.radius, p.borderWidth)}
      <Rank rank={rank} colour={mark} outline={p.outline} square={style === "pixel"} />
      <SuitMark suit={kind} x={66} y={14} size={22} fill={mark} />
      {court ? (
        <Buddy rank={rank} skin={p.skin} ink={p.ink(colour)} hat={p.hat(colour)} />
      ) : (
        <SuitMark
          suit={kind}
          x={21}
          y={58}
          size={58}
          fill={p.hollow ? "none" : mark}
          stroke={p.hollow ? colour : p.outline}
          strokeWidth={p.hollow ? 7 : p.outline ? 5 : 0}
        />
      )}
    </svg>
  );
}

const dots = (step: number, radius: number) =>
  Array.from({ length: 9 }, (_, row) =>
    Array.from({ length: 6 }, (_, col) => (
      <circle
        key={`${row}-${col}`}
        cx={16 + col * step}
        cy={16 + row * step}
        r={radius}
        fill="#fff"
        opacity=".5"
      />
    )),
  );

const BACKS: Record<CardStyle, React.ReactNode> = {
  candy: (
    <>
      {frame("#3a2a78", "#1d1630", 16, 4)}
      <SuitMark suit="HEARTS" x={13} y={17} size={22} fill="#8f7bff" />
      <SuitMark suit="CLUBS" x={65} y={17} size={22} fill="#8f7bff" />
      <SuitMark suit="SPADES" x={13} y={101} size={22} fill="#8f7bff" />
      <SuitMark suit="DIAMONDS" x={65} y={101} size={22} fill="#8f7bff" />
      <circle cx="50" cy="70" r="27" fill="#ffd166" stroke="#1d1630" strokeWidth="4" />
      <path
        d="M61 60c-9-10-24-4-24 10s15 20 24 10"
        fill="none"
        stroke="#1d1630"
        strokeWidth="8"
        strokeLinecap="round"
      />
    </>
  ),
  neon: (
    <>
      {frame("#171033", "#c77dff", 14, 4)}
      {["#4cc9ff", "#2df5a8", "#ffb000", "#ff4fa3"].map((c, i) => (
        <circle key={c} cx="50" cy="70" r={40 - i * 9} fill="none" stroke={c} strokeWidth="3" />
      ))}
    </>
  ),
  sticker: (
    <>
      {frame("#e8334a", "#141414", 10, 4)}
      {dots(14, 3)}
      <path
        d="M50 34l10 24 26 2-20 17 7 26-23-14-23 14 7-26-20-17 26-2Z"
        fill="#ffd166"
        stroke="#141414"
        strokeWidth="4"
        strokeLinejoin="round"
      />
    </>
  ),
  classic: (
    <>
      {frame("#fff", "#8a8a8a", 8, 3)}
      <rect x="9" y="9" width="82" height="122" rx="4" fill="#9e1b28" />
      <path
        d={Array.from(
          { length: 10 },
          (_, i) =>
            `M9 ${9 + i * 13.5}L91 ${Math.min(131, 91 + i * 13.5)}M91 ${9 + i * 13.5}L9 ${Math.min(131, 91 + i * 13.5)}`,
        ).join("")}
        stroke="#fff"
        strokeWidth="1"
        opacity=".5"
        fill="none"
      />
      <rect
        x="14"
        y="14"
        width="72"
        height="112"
        rx="3"
        fill="none"
        stroke="#fff"
        strokeWidth="2"
      />
      <ellipse cx="50" cy="70" rx="17" ry="24" fill="#9e1b28" stroke="#fff" strokeWidth="2" />
      <SuitMark suit="SPADES" x={40} y={60} size={20} fill="#fff" />
    </>
  ),
  vintage: (
    <>
      {frame("#2f4a3c", "#8a6d3b", 9, 3)}
      {[44, 33, 22].map((r) => (
        <path
          key={r}
          d={`M50 ${70 - r * 1.3}L${50 + r} 70 50 ${70 + r * 1.3} ${50 - r} 70Z`}
          fill="none"
          stroke="#d9bc7a"
          strokeWidth="2.5"
        />
      ))}
      <circle cx="50" cy="70" r="7" fill="#d9bc7a" />
    </>
  ),
  gold: (
    <>
      {frame("#141318", "#d4af37", 12, 3)}
      {Array.from({ length: 12 }, (_, i) => (
        <rect
          key={i}
          x="48"
          y="24"
          width="4"
          height="30"
          rx="2"
          fill="#d4af37"
          transform={`rotate(${i * 30} 50 70)`}
        />
      ))}
      <circle cx="50" cy="70" r="12" fill="#d4af37" />
    </>
  ),
  pixel: (
    <>
      {frame("#2a1e6b", "#111", 0, 7)}
      {Array.from({ length: 10 }, (_, j) =>
        Array.from({ length: 7 }, (_, i) =>
          (i + j) % 2 ? (
            <rect
              key={`${i}-${j}`}
              x={8 + i * 12}
              y={10 + j * 12}
              width="12"
              height="12"
              fill="#5a46c9"
            />
          ) : null,
        ),
      )}
      <rect x="27" y="47" width="46" height="46" fill="#ffc300" stroke="#111" strokeWidth="4" />
      <SuitMark suit="SPADES" x={32} y={52} size={36} fill="#111" />
    </>
  ),
  pastel: (
    <>
      {frame("#cbe6ff", "#5b8fc9", 20, 3)}
      {[
        [30, 34, 17],
        [68, 58, 23],
        [34, 92, 21],
        [70, 114, 13],
      ].map(([x, y, r]) => (
        <circle key={y} cx={x} cy={y} r={r} fill="#fff" opacity=".75" />
      ))}
    </>
  ),
};

export function CardBack({ style }: { style: CardStyle }) {
  return (
    <svg viewBox="0 0 100 140" aria-hidden="true" className="block size-full">
      {BACKS[style]}
    </svg>
  );
}
