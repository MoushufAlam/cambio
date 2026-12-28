import { notFound } from "next/navigation";
import { devPagesEnabled } from "@/components/dev/enabled";

/** Two phone-sized windows side by side, to judge the phone sketch from a laptop. */
export default function PhonesPage() {
  if (!devPagesEnabled()) notFound();
  return (
    <main className="flex flex-wrap items-start justify-center gap-8 p-6">
      {[4, 8].map((players) => (
        <figure key={players} className="flex flex-col items-center gap-2">
          <figcaption className="font-display text-xl">{players} players</figcaption>
          <iframe
            title={`Phone preview, ${players} players`}
            src={`/dev/phone?players=${players}`}
            className="h-[700px] w-[390px] rounded-[2.5rem] border-[10px] border-black"
          />
        </figure>
      ))}
    </main>
  );
}
