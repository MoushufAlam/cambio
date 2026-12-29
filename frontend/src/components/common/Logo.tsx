import { Card, INK, Lettering, SPADE } from "./Lettering";

/** "Cambio" with an ace of spades as its A (owner's choice, D-079). Needs the --logo-lilita font. */
export function AceArt({ id }: { id: string }) {
  return (
    <>
      <Lettering
        id={id}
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
  );
}

/** The game's logo: one picture named "Cambio", which cannot be selected like text. */
export function Logo({ className = "" }: { className?: string }) {
  return (
    <svg
      viewBox="26 38 464 164"
      role="img"
      aria-label="Cambio"
      className={`h-[1.8em] w-auto max-w-full select-none ${className}`}
    >
      <AceArt id="logo" />
    </svg>
  );
}
