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

export function Button({
  look = "primary",
  className = "",
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { look?: keyof typeof LOOKS }) {
  return (
    <button
      className={`rounded-xl px-5 py-3 font-display text-lg font-semibold transition disabled:cursor-wait disabled:opacity-60 ${LOOKS[look]} ${className}`}
      {...rest}
    />
  );
}
