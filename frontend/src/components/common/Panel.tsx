import type { ReactNode } from "react";

/** A rounded felt card with a title: the building block of the lobby screens. */
export function Panel({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="rounded-3xl bg-felt-800/85 p-5 shadow-card ring-1 ring-white/10 backdrop-blur">
      <h2 className="mb-3 font-display text-2xl font-semibold text-gold-300">{title}</h2>
      {children}
    </section>
  );
}
