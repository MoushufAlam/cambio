import type { ReactNode } from "react";

// Logo sketches for the owner to choose from, all drawn here. Nothing in the game uses them.
// Second batch: the owner liked only the first ones, so every idea grows from the dealt hand or the badge.

const INK = "#1d1b19";
const CREAM = "#fff7e6";
const GOLD = "#ffc83d";
const RUBY = "#d62839";
const MINT = "#2ee6a8";
const SKY = "#3b9dff";
const PINK = "#ff5d8f";
const PURPLE = "#8b5cf6";
const NIGHT = "#141b33";
const CANDY = [RUBY, "#f28c1b", "#139a6b", SKY, PURPLE, PINK];

const SUITS = {
  spade: "M0-12C6-5 12-1 12 4a6 6 0 0 1-10 4l3 7h-10l3-7a6 6 0 0 1-10-4C-12-1-6-5 0-12z",
  heart: "M0 12C-8 5-13 0-13-5a7 7 0 0 1 13-3 7 7 0 0 1 13 3C13 0 8 5 0 12z",
  diamond: "M0-13 10 0 0 13-10 0z",
  club: "M0-12a6 6 0 0 1 4 10 6 6 0 1 1-2 9l3 8h-10l3-8a6 6 0 1 1-2-9 6 6 0 0 1 4-10z",
};
type SuitName = keyof typeof SUITS;
const ORDER: SuitName[] = ["spade", "heart", "club", "diamond", "spade", "heart"];
const suitColour = (suit: SuitName) => (suit === "heart" || suit === "diamond" ? RUBY : INK);
const LETTERS = [..."CAMBIO"];
const FONT = { fontFamily: "var(--font-display), system-ui, sans-serif" };

function Text({
  x = 0,
  y = 0,
  size,
  fill = INK,
  children,
  stroke,
  width,
}: {
  x?: number;
  y?: number;
  size: number;
  fill?: string;
  children: ReactNode;
  stroke?: string;
  width?: number;
}) {
  return (
    <text
      x={x}
      y={y}
      textAnchor="middle"
      fontSize={size}
      fontWeight={700}
      fill={fill}
      style={FONT}
      stroke={stroke}
      strokeWidth={width}
      strokeLinejoin="round"
      paintOrder="stroke"
    >
      {children}
    </text>
  );
}

const Suit = ({
  suit,
  x,
  y,
  s = 1,
  fill,
}: {
  suit: SuitName;
  x: number;
  y: number;
  s?: number;
  fill?: string;
}) => (
  <path
    d={SUITS[suit]}
    transform={`translate(${x} ${y}) scale(${s})`}
    fill={fill ?? suitColour(suit)}
  />
);

const Card = ({
  w = 38,
  h = 56,
  fill = CREAM,
  edge = INK,
  children,
}: {
  w?: number;
  h?: number;
  fill?: string;
  edge?: string;
  children?: ReactNode;
}) => (
  <>
    <rect
      x={-w / 2}
      y={-h / 2}
      width={w}
      height={h}
      rx={6}
      fill={fill}
      stroke={edge}
      strokeWidth={3}
    />
    {children}
  </>
);

const Back = ({ fill = SKY }: { fill?: string }) => (
  <Card fill={fill}>
    <rect
      x={-13}
      y={-22}
      width={26}
      height={44}
      rx={4}
      fill="none"
      stroke={CREAM}
      strokeWidth={2}
    />
    <Text y={7} size={20} fill={CREAM}>
      C
    </Text>
  </Card>
);

/** A card at (x, y), tilted. */
const At = ({
  x,
  y,
  turn = 0,
  children,
}: {
  x: number;
  y: number;
  turn?: number;
  children: ReactNode;
}) => <g transform={`translate(${x} ${y}) rotate(${turn})`}>{children}</g>;

/** Cards along one curve, like a hand held out. */
function Fan({
  n,
  top = 56,
  radius = 200,
  step = 9.6,
  card,
}: {
  n: number;
  top?: number;
  radius?: number;
  step?: number;
  card: (i: number) => ReactNode;
}) {
  return (
    <>
      {Array.from({ length: n }, (_, i) => (
        <g
          key={i}
          transform={`rotate(${(i - (n - 1) / 2) * step} 120 ${top + radius}) translate(120 ${top})`}
        >
          {card(i)}
        </g>
      ))}
    </>
  );
}

const Letter = ({ i, fill }: { i: number; fill?: string }) => (
  <>
    <Text y={4} size={28} fill={fill ?? suitColour(ORDER[i])}>
      {LETTERS[i]}
    </Text>
    <Suit suit={ORDER[i]} x={0} y={18} s={0.45} fill={fill} />
  </>
);

/** The gold badge, with its shadow. */
function Badge({
  x = 120,
  y = 68,
  w = 172,
  h = 60,
  turn = -3,
  fill = GOLD,
  text = "Cambio!",
  colour = INK,
}: {
  x?: number;
  y?: number;
  w?: number;
  h?: number;
  turn?: number;
  fill?: string;
  text?: string;
  colour?: string;
}) {
  return (
    <g transform={`translate(${x} ${y}) rotate(${turn})`}>
      <rect x={-w / 2} y={-h / 2 + 6} width={w} height={h} rx={h * 0.3} fill="rgb(0 0 0 / 0.45)" />
      <rect
        x={-w / 2}
        y={-h / 2}
        width={w}
        height={h}
        rx={h * 0.3}
        fill={fill}
        stroke={INK}
        strokeWidth={5}
      />
      <Text y={h * 0.22} size={h * 0.66} fill={colour}>
        {text}
      </Text>
    </g>
  );
}

const HAND: [string, ReactNode][] = [
  [
    "Hand with suits",
    <Fan
      key="h"
      n={6}
      card={(i) => (
        <Card>
          <Letter i={i} />
        </Card>
      )}
    />,
  ],
  [
    "Candy hand",
    <Fan
      key="h"
      n={6}
      card={(i) => (
        <Card fill={CANDY[i]}>
          <Text y={10} size={30} fill={CREAM}>
            {LETTERS[i]}
          </Text>
        </Card>
      )}
    />,
  ],
  [
    "Golden hand",
    <Fan
      key="h"
      n={6}
      card={(i) => (
        <Card fill={GOLD}>
          <Text y={10} size={30}>
            {LETTERS[i]}
          </Text>
        </Card>
      )}
    />,
  ],
  [
    "Night hand",
    <Fan
      key="h"
      n={6}
      card={(i) => (
        <Card fill={NIGHT} edge={i % 2 ? PINK : MINT}>
          <Text y={10} size={30} fill={i % 2 ? PINK : MINT}>
            {LETTERS[i]}
          </Text>
        </Card>
      )}
    />,
  ],
  [
    "Hand with shout",
    <g key="h">
      <Fan
        n={6}
        top={38}
        card={(i) => (
          <Card w={36} h={52}>
            <Letter i={i} />
          </Card>
        )}
      />
      <Badge y={103} w={112} h={34} text="stack it!" />
    </g>,
  ],
  [
    "One card swapping",
    <g key="h">
      {LETTERS.map((_, i) => (
        <At key={i} x={25 + i * 38} y={i === 3 ? 42 : 76} turn={i === 3 ? 14 : 0}>
          <Card w={34} h={52} fill={i === 3 ? GOLD : CREAM}>
            <Letter i={i} />
          </Card>
        </At>
      ))}
      <path
        d="M143 80q16 16 0 30M137 109l6 2 2-7"
        fill="none"
        stroke={MINT}
        strokeWidth={4}
        strokeLinecap="round"
      />
    </g>,
  ],
  [
    "Table hand, two rows",
    <g key="h">
      {LETTERS.map((_, i) => (
        <At key={i} x={76 + (i % 3) * 44} y={i < 3 ? 33 : 96} turn={((i % 3) - 1) * 3}>
          <Card>
            <Letter i={i} />
          </Card>
        </At>
      ))}
    </g>,
  ],
  [
    "Thrown on the table",
    <g key="h">
      {LETTERS.map((_, i) => (
        <At
          key={i}
          x={30 + i * 36}
          y={[70, 56, 76, 58, 74, 62][i]}
          turn={[-16, 10, -5, 14, -11, 8][i]}
        >
          <Card w={38}>
            <Letter i={i} />
          </Card>
        </At>
      ))}
    </g>,
  ],
  [
    "Hand with a hidden one",
    <Fan
      key="h"
      n={7}
      step={9.2}
      card={(i) =>
        i < 6 ? (
          <Card w={33}>
            <Letter i={i} />
          </Card>
        ) : (
          <g transform="scale(.87 1)">
            <Back fill={RUBY} />
          </g>
        )
      }
    />,
  ],
  [
    "Real card corners",
    <Fan
      key="h"
      n={6}
      top={66}
      radius={170}
      step={11}
      card={(i) => (
        <Card w={50} h={78}>
          <Text x={-13} y={-18} size={24} fill={suitColour(ORDER[i])}>
            {LETTERS[i]}
          </Text>
          <Suit suit={ORDER[i]} x={-13} y={-4} s={0.55} />
        </Card>
      )}
    />,
  ],
  [
    "Word over the hand",
    <g key="h">
      <Fan n={5} top={36} radius={110} step={19} card={(i) => <Back fill={CANDY[i]} />} />
      <Text x={120} y={122} size={44} fill={CREAM} stroke={INK} width={8}>
        CAMBIO
      </Text>
    </g>,
  ],
  [
    "Ace to King hand",
    <Fan
      key="h"
      n={6}
      card={(i) => (
        <Card>
          <Text x={-9} y={-14} size={13} fill={suitColour(ORDER[i])}>
            {["A", "K", "Q", "J", "10", "9"][i]}
          </Text>
          <Text y={14} size={27}>
            {LETTERS[i]}
          </Text>
        </Card>
      )}
    />,
  ],
];

const BADGE: [string, ReactNode][] = [
  [
    "Badge on a hand",
    <g key="b">
      <Fan
        n={5}
        top={32}
        radius={120}
        step={17}
        card={(i) => (
          <Card>
            <Suit suit={ORDER[i]} x={0} y={-12} s={0.9} />
          </Card>
        )}
      />
      <Badge y={96} />
    </g>,
  ],
  [
    "Two cards behind",
    <g key="b">
      <At x={60} y={32} turn={-22}>
        <Back />
      </At>
      <At x={180} y={32} turn={22}>
        <Back fill={PINK} />
      </At>
      <Badge y={88} />
    </g>,
  ],
  [
    "Crowned badge",
    <g key="b">
      <Badge y={80} />
      <path
        d="M94 47 88 14l18 15 14-22 14 22 18-15-6 33z"
        fill={GOLD}
        stroke={INK}
        strokeWidth={5}
        strokeLinejoin="round"
      />
    </g>,
  ],
  [
    "Badge with swap arrows",
    <g key="b">
      <path
        d="M62 24q58-30 116 0M168 9l12 16-20 4"
        fill="none"
        stroke={MINT}
        strokeWidth={7}
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M178 112q-58 30-116 0M72 127l-12-16 20-4"
        fill="none"
        stroke={CREAM}
        strokeWidth={7}
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Badge y={68} w={166} />
    </g>,
  ],
  [
    "Double-layer sticker",
    <g key="b">
      <Badge y={74} w={184} h={66} turn={5} fill={RUBY} text="" />
      <Badge y={66} w={176} h={62} turn={-4} />
    </g>,
  ],
  [
    "Badge with suits",
    <g key="b">
      <Badge />
      <Suit suit="spade" x={32} y={24} s={1.3} fill={CREAM} />
      <Suit suit="heart" x={208} y={24} s={1.2} />
      <Suit suit="diamond" x={34} y={110} s={1.1} />
      <Suit suit="club" x={206} y={110} s={1.2} fill={CREAM} />
    </g>,
  ],
  [
    "Sunburst badge",
    <g key="b">
      {Array.from({ length: 12 }, (_, i) => (
        <path
          key={i}
          d="M0 0-9-64H9z"
          transform={`translate(120 66) rotate(${i * 30})`}
          fill={GOLD}
          opacity={0.35}
        />
      ))}
      <Badge />
    </g>,
  ],
  [
    "Peeking over",
    <g key="b">
      <circle cx={104} cy={38} r={14} fill={CREAM} stroke={INK} strokeWidth={4} />
      <circle cx={136} cy={38} r={14} fill={CREAM} stroke={INK} strokeWidth={4} />
      <circle cx={108} cy={35} r={6} fill={INK} />
      <circle cx={140} cy={35} r={6} fill={INK} />
      <Badge y={78} turn={0} />
      <rect x={62} y={43} width={20} height={14} rx={7} fill={CREAM} stroke={INK} strokeWidth={4} />
      <rect
        x={158}
        y={43}
        width={20}
        height={14}
        rx={7}
        fill={CREAM}
        stroke={INK}
        strokeWidth={4}
      />
    </g>,
  ],
  [
    "Shouting badge",
    <g key="b">
      <path
        d="M82 88 70 122l44-32z"
        fill={GOLD}
        stroke={INK}
        strokeWidth={5}
        strokeLinejoin="round"
      />
      <Badge y={62} w={186} h={68} turn={0} />
      <rect x={84} y={86} width={26} height={7} fill={GOLD} />
    </g>,
  ],
  [
    "Slapped by a card",
    <g key="b">
      <Badge x={108} y={86} />
      <At x={204} y={52} turn={24}>
        <Card>
          <Suit suit="spade" x={0} y={0} s={1.1} />
        </Card>
      </At>
      <path
        d="M184 8l-6-5M178 22l-10-3M180 38h-10"
        stroke={CREAM}
        strokeWidth={4}
        strokeLinecap="round"
      />
    </g>,
  ],
  [
    "Badge of cards",
    <g key="b">
      {[..."Cambio!"].map((c, i) => (
        <At key={i} x={24 + i * 32} y={68 + (i % 2 ? -4 : 4)} turn={i % 2 ? 4 : -4}>
          <rect x={-15} y={-24} width={30} height={50} rx={7} fill="rgb(0 0 0 / 0.45)" />
          <Card w={30} h={48} fill={GOLD}>
            <Text y={9} size={27}>
              {c}
            </Text>
          </Card>
        </At>
      ))}
    </g>,
  ],
  [
    "Round badge",
    <g key="b">
      <circle cx={120} cy={71} r={58} fill="rgb(0 0 0 / 0.45)" />
      <circle cx={120} cy={65} r={58} fill={GOLD} stroke={INK} strokeWidth={5} />
      <circle
        cx={120}
        cy={65}
        r={47}
        fill="none"
        stroke={INK}
        strokeWidth={2}
        strokeDasharray="3 5"
      />
      <Badge y={66} w={150} h={46} turn={-8} fill={CREAM} />
    </g>,
  ],
];

function Sheet({
  title,
  letter,
  ideas,
}: {
  title: string;
  letter: string;
  ideas: [string, ReactNode][];
}) {
  return (
    <section aria-label={title}>
      <h2 className="mt-6 mb-3 font-display text-xl text-gold-300">{title}</h2>
      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {ideas.map(([name, art], i) => (
          <li key={name} className="rounded-2xl bg-felt-950 p-3">
            <svg viewBox="0 0 240 132" className="h-40 w-full" role="img" aria-label={name}>
              {art}
            </svg>
            <p className="text-center font-bold">
              {letter}
              {i + 1}. {name}
            </p>
          </li>
        ))}
      </ul>
    </section>
  );
}

export function LogoIdeas() {
  return (
    <main className="mx-auto w-full max-w-5xl px-4 py-6">
      <h1 className="font-display text-2xl">
        Logo ideas, second round: tell me the codes you like
      </h1>
      <Sheet title="From the dealt hand" letter="H" ideas={HAND} />
      <Sheet title="From the badge" letter="B" ideas={BADGE} />
    </main>
  );
}
