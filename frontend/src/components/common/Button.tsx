import type { ButtonHTMLAttributes } from "react";

const LOOKS = {
  primary:
    "bg-gold-400 text-ink shadow-chunky hover:bg-gold-300 active:translate-y-[3px] active:shadow-none",
  secondary:
    "bg-felt-600 text-cream shadow-chunky hover:bg-felt-500 active:translate-y-[3px] active:shadow-none",
  light:
    "bg-cream text-ink shadow-chunky hover:bg-white active:translate-y-[3px] active:shadow-none",
  ghost: "bg-transparent text-cream underline-offset-4 hover:underline",
} as const;

// "small" is for the game table, where height is precious; it stays big enough to tap (44 px).
const SIZES = { normal: "px-5 py-3 text-lg", small: "min-h-11 px-3 py-1 text-sm" } as const;

export function Button({
  look = "primary",
  size = "normal",
  className = "",
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  look?: keyof typeof LOOKS;
  size?: keyof typeof SIZES;
}) {
  return (
    <button
      className={`rounded-xl font-display font-semibold transition ${SIZES[size]} disabled:cursor-wait disabled:opacity-60 ${LOOKS[look]} ${className}`}
      {...rest}
    />
  );
}
