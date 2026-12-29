/**
 * The game's logo: the gold "Cambio!" badge of the results screen (owner's choice, D-078). The exclamation
 * mark is drawn by the style sheet, so the name itself stays plain "Cambio".
 */
export function Logo({ className = "" }: { className?: string }) {
  return (
    <span className={`logo-badge ${className}`}>
      <span>Cambio</span>
    </span>
  );
}
