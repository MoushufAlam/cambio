import type { ReactNode } from "react";

export const inputClass =
  "w-full rounded-xl border-2 border-felt-500 bg-felt-950/60 px-3 py-2 text-lg text-cream placeholder:text-cream/40 focus:border-gold-400 focus:outline-none";

/** A label wrapped around its input, so clicking the text focuses the box and screen readers read both together. */
export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="flex flex-col gap-1 text-sm font-bold text-cream-200">
      {label}
      {children}
    </label>
  );
}
