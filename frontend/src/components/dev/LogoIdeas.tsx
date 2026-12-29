import type { ReactNode } from "react";

// Logo proposals for the owner to choose from. Nothing in the game uses them.
// Built the way hit game logos are: chunky letters, stacked outlines around the whole word, depth below,
// a shine on top, and one letter that belongs to the game.

const INK = "#1b1020";
const CREAM = "#fff7e6";
const SPADE = "M0-12C6-5 12-1 12 4a6 6 0 0 1-10 4l3 7h-10l3-7a6 6 0 0 1-10-4C-12-1-6-5 0-12z";

/** One letter's place: its centre, baseline and tilt. A missing char leaves room for a drawing. */
interface Spot {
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
function Lettering({ id, spots, style }: { id: string; spots: Spot[]; style: Style }) {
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
function Card({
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

const row = (chars: string, xs: number[], ys: number[], turns: number[]): Spot[] =>
  [...chars].map((char, i) => ({ char, x: xs[i], y: ys[i], turn: turns[i] }));

const BACKDROP = ["#f0527a", "#ffb703", "#06c28a", "#3a9bff", "#8b5cf6"];

const LOGOS: { name: string; like: string; ground: string; art: ReactNode }[] = [
  {
    name: "Ace in the word",
    like: "Balatro: a real card is one of the letters",
    ground: "#0d3b33",
    art: (
      <>
        <Lettering
          id="a"
          spots={[
            { char: "C", x: 82, y: 148, turn: -6 },
            { char: "M", x: 226, y: 146 },
            { char: "B", x: 308, y: 146, turn: 2 },
            { char: "I", x: 362, y: 148, turn: -2 },
            { char: "O", x: 424, y: 148, turn: 6 },
          ]}
          style={{
            font: "--logo-lilita",
            size: 108,
            fill: ["#fffdf5", "#ffe2a8"],
            rings: [
              [INK, 11],
              ["#d62839", 6],
            ],
            depth: 10,
            side: INK,
          }}
        />
        <Card x={150} y={104} turn={-9}>
          <text
            y={20}
            textAnchor="middle"
            fontSize={62}
            fill={INK}
            style={{ fontFamily: "var(--logo-lilita)" }}
          >
            A
          </text>
          <path d={SPADE} transform="translate(0 34) scale(.7)" fill={INK} />
          <path d={SPADE} transform="translate(-22 -33) scale(.55)" fill={INK} />
        </Card>
      </>
    ),
  },
  {
    name: "Bounce",
    like: "Stumble Guys: fat tilted letters, thick double outline",
    ground: "#2456c8",
    art: (
      <Lettering
        id="b"
        spots={row(
          "CAMBIO",
          [70, 144, 232, 318, 374, 436],
          [140, 128, 142, 126, 142, 132],
          [-10, 7, -4, 8, -7, 10],
        )}
        style={{
          font: "--logo-lucky",
          size: 112,
          fill: ["#fff36b", "#ffb21e", "#ff6a1a"],
          rings: [
            [INK, 16],
            [CREAM, 10],
            [INK, 4],
          ],
          depth: 12,
          side: INK,
        }}
      />
    ),
  },
  {
    name: "Arched over the hand",
    like: "UNO and Pummel Party: big arched name with cards fanned behind",
    ground: "#7a1630",
    art: (
      <>
        {BACKDROP.map((c, i) => (
          <g key={c} transform={`rotate(${(i - 2) * 19} 260 230)`}>
            <Card x={260} y={70} w={60} h={90} face={c}>
              <rect
                x={-20}
                y={-35}
                width={40}
                height={70}
                rx={6}
                fill="none"
                stroke={CREAM}
                strokeWidth={4}
              />
            </Card>
          </g>
        ))}
        <Lettering
          id="c"
          spots={row(
            "CAMBIO",
            [78, 146, 232, 316, 370, 432],
            [182, 162, 152, 152, 162, 182],
            [-13, -8, -2, 3, 9, 14],
          )}
          style={{
            font: "--logo-titan",
            size: 96,
            fill: ["#ffffff", "#ffe27a"],
            rings: [
              [INK, 14],
              ["#139a6b", 8],
              [INK, 2],
            ],
            depth: 11,
            side: INK,
          }}
        />
      </>
    ),
  },
  {
    name: "The peek",
    like: "Among Us: one letter is a character",
    ground: "#241a3d",
    art: (
      <>
        <Lettering
          id="d"
          spots={row(
            "CAMBI",
            [66, 138, 224, 306, 367],
            [146, 146, 146, 146, 146],
            [-4, 3, -2, 3, -3],
          )}
          style={{
            font: "--logo-lilita",
            size: 108,
            fill: ["#8dfbd4", "#14b98a"],
            rings: [
              [INK, 12],
              [CREAM, 7],
              [INK, 3],
            ],
            depth: 9,
            side: INK,
          }}
        />
        <g transform="translate(6 0)">
          <circle cx={438} cy={115} r={46} fill={INK} />
          <circle cx={438} cy={109} r={45} fill={INK} />
          <circle cx={438} cy={109} r={38} fill="#ffc83d" />
          <ellipse cx={424} cy={100} rx={11} ry={15} fill="white" stroke={INK} strokeWidth={4} />
          <ellipse cx={451} cy={100} rx={11} ry={15} fill="white" stroke={INK} strokeWidth={4} />
          <circle cx={429} cy={104} r={6} fill={INK} />
          <circle cx={456} cy={104} r={6} fill={INK} />
          <path
            d="M424 128q15 11 30-2"
            fill="none"
            stroke={INK}
            strokeWidth={5}
            strokeLinecap="round"
          />
        </g>
      </>
    ),
  },
  {
    name: "Neon table",
    like: "Liar's Bar: glowing tubes in a dark room",
    ground: "#120812",
    art: (
      <g style={{ fontFamily: "var(--logo-bungee)" }} fontSize={82} textAnchor="middle">
        {[
          ["#ff2e63", 22, 0.35],
          ["#ff2e63", 11, 1],
          ["#ffd9e4", 4, 1],
        ].map(([c, w, o]) => (
          <g
            key={`${c}${w}`}
            fill="none"
            stroke={c as string}
            strokeWidth={w as number}
            opacity={o as number}
            strokeLinejoin="round"
            style={w === 22 ? { filter: "blur(9px)" } : undefined}
          >
            <text x={260} y={156}>
              CAMBIO
            </text>
            <path d="M70 186H450" strokeLinecap="round" />
          </g>
        ))}
        <path
          d={SPADE}
          transform="translate(260 44) scale(1.7)"
          fill="none"
          stroke="#37f2c0"
          strokeWidth={2.4}
        />
      </g>
    ),
  },
  {
    name: "Royal gold",
    like: "Slay the Spire: warm storybook gold",
    ground: "#2a1108",
    art: (
      <>
        <path
          d="M210 62 196 16l34 24 30-34 30 34 34-24-14 46z"
          fill="#ffc83d"
          stroke={INK}
          strokeWidth={9}
          strokeLinejoin="round"
        />
        <Lettering
          id="f"
          spots={row(
            "CAMBIO",
            [80, 150, 236, 318, 372, 436],
            [160, 152, 148, 148, 152, 160],
            [-7, -4, -1, 1, 4, 7],
          )}
          style={{
            font: "--logo-titan",
            size: 94,
            fill: ["#fff6c2", "#ffcb3d", "#c9760a"],
            rings: [
              [INK, 12],
              ["#8c1c13", 7],
              [INK, 2],
            ],
            depth: 9,
            side: "#3d0c06",
          }}
        />
      </>
    ),
  },
  {
    name: "The swap",
    like: "Stumble Guys: one huge word, plus the swap the name means",
    ground: "#0b6e7a",
    art: (
      <>
        <Card x={74} y={58} turn={-16} w={50} h={72} face="#ff5d8f" />
        <Card x={446} y={58} turn={16} w={50} h={72} face="#ffc83d" />
        <path
          d="M120 42q140-52 278-6M386 14l14 22-25 6"
          fill="none"
          stroke={CREAM}
          strokeWidth={10}
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M404 196q-140 34-286 0M134 214l-18-18 24-10"
          fill="none"
          stroke="#8dfbd4"
          strokeWidth={10}
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <Lettering
          id="g"
          spots={row(
            "CAMBIO",
            [86, 160, 250, 336, 392, 454],
            [148, 148, 148, 148, 148, 148],
            [-3, 2, -2, 2, -2, 3],
          )}
          style={{
            font: "--logo-lucky",
            size: 116,
            fill: ["#ffffff", "#bff4ff"],
            rings: [
              [INK, 14],
              ["#ff6a1a", 8],
              [INK, 2],
            ],
            depth: 13,
            side: INK,
          }}
        />
      </>
    ),
  },
  {
    name: "Card letters, solid",
    like: "Balatro and UNO: the letters are cards with real depth",
    ground: "#14532d",
    art: (
      <>
        {[..."CAMBIO"].map((c, i) => (
          <g key={c + i} transform={`rotate(${(i - 2.5) * 12} 260 420)`}>
            <Card x={260} y={104} w={62} h={92} face={BACKDROP[i % 5]}>
              <rect
                x={-25}
                y={-40}
                width={50}
                height={80}
                rx={6}
                fill="none"
                stroke={CREAM}
                strokeWidth={3}
              />
              <text
                y={21}
                textAnchor="middle"
                fontSize={60}
                fill={CREAM}
                stroke={INK}
                strokeWidth={8}
                paintOrder="stroke"
                strokeLinejoin="round"
                style={{ fontFamily: "var(--logo-titan)" }}
              >
                {c}
              </text>
            </Card>
          </g>
        ))}
      </>
    ),
  },
];

export function LogoIdeas() {
  return (
    <main className="mx-auto w-full max-w-6xl px-4 py-6">
      <h1 className="mb-4 font-display text-2xl">Logo proposals: tell me the number</h1>
      <ul className="grid gap-4 md:grid-cols-2">
        {LOGOS.map(({ name, like, ground, art }, i) => (
          <li key={name} className="rounded-2xl p-3" style={{ backgroundColor: ground }}>
            <svg viewBox="0 0 520 220" className="w-full" role="img" aria-label={name}>
              {art}
            </svg>
            <p className="text-center font-bold">
              {i + 1}. {name}
            </p>
            <p className="text-center text-sm opacity-75">Idea from {like}</p>
          </li>
        ))}
      </ul>
    </main>
  );
}
