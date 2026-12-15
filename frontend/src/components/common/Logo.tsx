import { SuitIcon } from "./SuitIcon";

/** The word "Cambio" with a pair of suits. Plain text underneath, so it reads correctly everywhere. */
export function Logo({ className = "" }: { className?: string }) {
  return (
    <span
      className={`inline-flex items-center gap-2 font-display font-bold tracking-wide ${className}`}
    >
      <SuitIcon suit="spades" className="size-[0.7em] text-cream" />
      <span>Cambio</span>
      <SuitIcon suit="hearts" className="size-[0.7em] text-ruby" />
    </span>
  );
}
