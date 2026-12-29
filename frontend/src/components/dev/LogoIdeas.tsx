import type { ReactNode, SVGProps } from "react";
import { Logo } from "@/components/common/Logo";

// Logo sketches for the owner to choose from, all drawn here. Nothing in the game uses them.

const INK = "#1d1b19";
const CREAM = "#fff7e6";
const GOLD = "#ffc83d";
const RUBY = "#d62839";
const MINT = "#2ee6a8";
const SKY = "#3b9dff";
const PINK = "#ff5d8f";

const SPADE = "M0 -12C6 -5 12 -1 12 4a6 6 0 0 1-10 4l3 7h-10l3-7a6 6 0 0 1-10-4C-12-1-6-5 0-12z";
const HEART = "M0 12C-8 5-13 0-13-5a7 7 0 0 1 13-3 7 7 0 0 1 13 3C13 0 8 5 0 12z";
const DIAMOND = "M0-13 10 0 0 13-10 0z";

function Word({
  children = "CAMBIO",
  size = 36,
  ...rest
}: SVGProps<SVGTextElement> & { size?: number }) {
  return (
    <text
      x={120}
      y={72}
      textAnchor="middle"
      fontSize={size}
      fontWeight={700}
      style={{ fontFamily: "var(--font-display), system-ui, sans-serif" }}
      fill={CREAM}
      {...rest}
    >
      {children}
    </text>
  );
}

const Art = ({ children }: { children: ReactNode }) => (
  <svg viewBox="0 0 240 130" className="h-36 w-full">
    {children}
  </svg>
);

const Card = ({
  x,
  y,
  turn = 0,
  fill = CREAM,
  children,
}: {
  x: number;
  y: number;
  turn?: number;
  fill?: string;
  children?: ReactNode;
}) => (
  <g transform={`translate(${x} ${y}) rotate(${turn})`}>
    <rect x={-19} y={-27} width={38} height={54} rx={6} fill={fill} stroke={INK} strokeWidth={3} />
    {children}
  </g>
);

const Letter = ({ char, fill = INK }: { char: string; fill?: string }) => (
  <Word x={0} y={9} size={26} fill={fill}>
    {char}
  </Word>
);

const burst = Array.from({ length: 28 }, (_, i) => {
  const angle = (Math.PI * i) / 14;
  const reach = i % 2 ? 0.74 : 1;
  return `${120 + Math.cos(angle) * 112 * reach},${65 + Math.sin(angle) * 62 * reach}`;
}).join(" ");

const IDEAS: [string, ReactNode][] = [
  [
    "Dealt hand",
    <>
      {[..."CAMBIO"].map((c, i) => (
        <Card key={i} x={35 + i * 34} y={65 + Math.abs(i - 2.5) * 6} turn={(i - 2.5) * 9}>
          <Letter char={c} fill={i % 2 ? RUBY : INK} />
        </Card>
      ))}
    </>,
  ],
  [
    "The swap",
    <>
      <path
        d="M60 40Q120 0 180 40"
        fill="none"
        stroke={GOLD}
        strokeWidth={7}
        strokeLinecap="round"
      />
      <path d="M183 22v22h-22" fill="none" stroke={GOLD} strokeWidth={7} strokeLinecap="round" />
      <path
        d="M180 92Q120 132 60 92"
        fill="none"
        stroke={MINT}
        strokeWidth={7}
        strokeLinecap="round"
      />
      <path d="M57 110V88h22" fill="none" stroke={MINT} strokeWidth={7} strokeLinecap="round" />
      <Word size={44} y={81} />
    </>,
  ],
  [
    "Neon sign",
    <>
      <rect
        x={22}
        y={24}
        width={196}
        height={82}
        rx={22}
        fill="#120a24"
        stroke={PINK}
        strokeWidth={5}
      />
      <Word
        size={42}
        y={80}
        fill="none"
        stroke={MINT}
        strokeWidth={2.5}
        style={{ fontFamily: "var(--font-display)", filter: `drop-shadow(0 0 7px ${MINT})` }}
      />
    </>,
  ],
  [
    "Comic burst",
    <>
      <polygon points={burst} fill={RUBY} stroke={INK} strokeWidth={4} />
      <Word size={38} y={78} stroke={INK} strokeWidth={6} paintOrder="stroke">
        CAMBIO!
      </Word>
    </>,
  ],
  [
    "The peek",
    <>
      <Card x={47} y={65} turn={-10}>
        <path d="M-14 0Q0 -15 14 0Q0 15 -14 0z" fill="white" stroke={INK} strokeWidth={2.5} />
        <circle r={5} fill={INK} />
        <circle cx={2} cy={-2} r={1.6} fill="white" />
      </Card>
      <Word x={150} />
    </>,
  ],
  [
    "Face-down stack",
    <>
      <Card x={42} y={70} turn={-20} fill={SKY} />
      <Card x={52} y={66} turn={-6} fill={PINK} />
      <Card x={64} y={65} turn={9} fill={GOLD}>
        <Letter char="C" />
      </Card>
      <Word x={158} size={33} />
    </>,
  ],
  [
    "King of Cambio",
    <>
      <path
        d="M94 42 88 10l18 15 14-22 14 22 18-15-6 32z"
        fill={GOLD}
        stroke={INK}
        strokeWidth={4}
      />
      <Word size={46} y={94} />
    </>,
  ],
  [
    "Suit in the O",
    <>
      <Word x={104} size={46} y={82}>
        CAMBI
      </Word>
      <circle cx={200} cy={66} r={24} fill={RUBY} stroke={CREAM} strokeWidth={4} />
      <path d={HEART} transform="translate(200 67)" fill={CREAM} />
    </>,
  ],
  [
    "Shout bubble",
    <>
      <path
        d="M40 18h160a20 20 0 0 1 20 20v40a20 20 0 0 1-20 20h-96l-34 26 8-26H40a20 20 0 0 1-20-20V38a20 20 0 0 1 20-20z"
        fill={CREAM}
        stroke={INK}
        strokeWidth={4}
      />
      <Word size={40} fill={INK}>
        Cambio!
      </Word>
    </>,
  ],
  [
    "Arcade",
    <>
      <rect
        x={14}
        y={30}
        width={212}
        height={70}
        fill="#14102b"
        stroke={GOLD}
        strokeWidth={6}
        strokeDasharray="10 6"
      />
      <Word
        size={34}
        y={78}
        fill={SKY}
        style={{ fontFamily: "var(--font-geist-mono), monospace", letterSpacing: 4 }}
      />
      <Word
        size={34}
        x={117}
        y={75}
        fill={CREAM}
        style={{ fontFamily: "var(--font-geist-mono), monospace", letterSpacing: 4 }}
      />
    </>,
  ],
  [
    "Chunky 3D",
    <>
      {[10, 8, 6, 4, 2].map((d) => (
        <Word key={d} size={50} x={120 + d} y={80 + d} fill={d === 10 ? INK : "#a96d00"} />
      ))}
      <Word size={50} y={80} fill={GOLD} stroke={INK} strokeWidth={2} />
    </>,
  ],
  [
    "Club seal",
    <>
      <circle cx={120} cy={65} r={60} fill={CREAM} stroke={INK} strokeWidth={4} />
      <circle
        cx={120}
        cy={65}
        r={47}
        fill="none"
        stroke={RUBY}
        strokeWidth={3}
        strokeDasharray="4 5"
      />
      <rect x={44} y={50} width={152} height={34} rx={8} fill={RUBY} stroke={INK} strokeWidth={3} />
      <Word size={28} y={77} />
      <path d={SPADE} transform="translate(120 29) scale(.8)" fill={INK} />
      <path d={DIAMOND} transform="translate(120 102) scale(.8)" fill={RUBY} />
    </>,
  ],
  [
    "Ribbon",
    <>
      <path
        d="M10 56h40v42H10l14-21zM230 56h-40v42h40l-14-21z"
        fill="#a3172a"
        stroke={INK}
        strokeWidth={3}
      />
      <rect x={34} y={38} width={172} height={48} rx={6} fill={RUBY} stroke={INK} strokeWidth={4} />
      <Word size={34} y={74} />
    </>,
  ],
  [
    "Two cards trading",
    <>
      <Card x={92} y={52} turn={-18}>
        <Letter char="C" />
      </Card>
      <Card x={148} y={52} turn={18}>
        <Letter char="!" fill={RUBY} />
      </Card>
      <Word size={30} y={116} />
    </>,
  ],
  [
    "Diamond monogram",
    <>
      <rect
        x={82}
        y={14}
        width={76}
        height={76}
        rx={12}
        transform="rotate(45 120 52)"
        fill={MINT}
        stroke={INK}
        strokeWidth={4}
      />
      <Word size={42} y={67} fill={INK}>
        C!
      </Word>
      <Word size={24} y={126} style={{ fontFamily: "var(--font-display)", letterSpacing: 8 }} />
    </>,
  ],
  [
    "Four suits",
    <>
      {[
        [SPADE, INK],
        [HEART, RUBY],
        [DIAMOND, RUBY],
        [SPADE, INK],
      ].map(([d, fill], i) => (
        <g key={i} transform={`translate(${75 + i * 30} 34)`}>
          <rect x={-13} y={-17} width={26} height={34} rx={5} fill={CREAM} />
          <path
            d={
              i === 3
                ? "M0-12a6 6 0 0 1 4 10 6 6 0 1 1-2 9l3 8h-10l3-8a6 6 0 1 1-2-9 6 6 0 0 1 4-10z"
                : d
            }
            fill={fill}
            transform="scale(.8)"
          />
        </g>
      ))}
      <Word size={44} y={104} />
    </>,
  ],
  [
    "Jumping letters",
    <>
      {[..."CAMBIO"].map((c, i) => (
        <Word
          key={i}
          x={40 + i * 32}
          y={i % 2 ? 68 : 86}
          size={46}
          fill={[GOLD, PINK, MINT, SKY, GOLD, PINK][i]}
          stroke={INK}
          strokeWidth={7}
          paintOrder="stroke"
          transform={`rotate(${i % 2 ? 9 : -9} ${40 + i * 32} 70)`}
        >
          {c}
        </Word>
      ))}
    </>,
  ],
  [
    "Retro sunset",
    <>
      <path d="M55 82a65 65 0 0 1 130 0z" fill={GOLD} />
      {[36, 52, 66].map((y, i) => (
        <rect
          key={y}
          x={50}
          y={y}
          width={140}
          height={3 + i}
          fill="var(--color-felt-950, #06251a)"
        />
      ))}
      <rect x={30} y={82} width={180} height={5} rx={2} fill={PINK} />
      <Word size={34} y={118} />
    </>,
  ],
  [
    "Winking card",
    <>
      <Card x={52} y={65} turn={-8}>
        <circle cx={-7} cy={-7} r={3.5} fill={INK} />
        <path d="M3-7q5-5 10 0" fill="none" stroke={INK} strokeWidth={3} strokeLinecap="round" />
        <path d="M-10 6q10 13 20 0z" fill={RUBY} stroke={INK} strokeWidth={2.5} />
      </Card>
      <Word x={152} />
    </>,
  ],
  [
    "Slammed card",
    <>
      <path
        d="M22 38 5 28M20 66H2M24 94 8 106"
        stroke={GOLD}
        strokeWidth={6}
        strokeLinecap="round"
      />
      <Card x={52} y={66} turn={14}>
        <path d={SPADE} fill={INK} />
      </Card>
      <Word x={156} size={35} fill={GOLD} transform="skewX(-10)" dx={14} />
    </>,
  ],
];

export function LogoIdeas() {
  return (
    <main className="mx-auto w-full max-w-5xl px-4 py-6">
      <h1 className="mb-4 font-display text-2xl">Logo ideas: tell me the numbers you like</h1>
      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <li className="flex flex-col rounded-2xl border-2 border-gold-400 bg-felt-950 p-3">
          <div className="grid h-36 place-items-center">
            <Logo className="text-4xl" />
          </div>
          <p className="text-center font-bold">0. The badge (now the logo)</p>
        </li>
        {IDEAS.map(([name, art], i) => (
          <li key={name} className="rounded-2xl bg-felt-950 p-3">
            <Art>{art}</Art>
            <p className="text-center font-bold">
              {i + 1}. {name}
            </p>
          </li>
        ))}
      </ul>
    </main>
  );
}
