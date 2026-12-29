import { notFound } from "next/navigation";
import { Bungee, Lilita_One, Luckiest_Guy, Titan_One } from "next/font/google";
import { devPagesEnabled } from "@/components/dev/enabled";
import { LogoIdeas } from "@/components/dev/LogoIdeas";

// Free game-style fonts (see docs/REFERENCES.md), loaded only for this sheet.
const lilita = Lilita_One({ variable: "--logo-lilita", weight: "400", subsets: ["latin"] });
const lucky = Luckiest_Guy({ variable: "--logo-lucky", weight: "400", subsets: ["latin"] });
const titan = Titan_One({ variable: "--logo-titan", weight: "400", subsets: ["latin"] });
const bungee = Bungee({ variable: "--logo-bungee", weight: "400", subsets: ["latin"] });

export default function LogosPage() {
  if (!devPagesEnabled()) notFound();
  return (
    <div className={[lilita, lucky, titan, bungee].map((f) => f.variable).join(" ")}>
      <LogoIdeas />
    </div>
  );
}
