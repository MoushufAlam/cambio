"use client";

import { useEffect, useRef, type ReactNode } from "react";

/** Turns a card over when what it shows changes: a reveal flips up, and flips back when its time is up. */
export function Turning({ face, children }: { face: string; children: ReactNode }) {
  const node = useRef<HTMLSpanElement>(null);
  const before = useRef("back");
  useEffect(() => {
    if (before.current === face) return;
    before.current = face;
    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
    node.current?.animate?.(
      [
        { transform: "perspective(500px) rotateY(90deg) scale(1.15)" },
        { transform: "perspective(500px) rotateY(0deg) scale(1)" },
      ],
      { duration: 340, easing: "cubic-bezier(0.3, 0.7, 0.3, 1.4)" },
    );
  }, [face]);
  return (
    <span ref={node} data-picture className="block">
      {children}
    </span>
  );
}
