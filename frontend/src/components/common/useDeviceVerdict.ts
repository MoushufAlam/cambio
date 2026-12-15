"use client";

import { useSyncExternalStore } from "react";
import { deviceVerdict, type DeviceVerdict } from "@/lib/deviceGate";

const COARSE = "(pointer: coarse)";

function subscribe(onChange: () => void): () => void {
  const pointer = window.matchMedia(COARSE);
  window.addEventListener("resize", onChange);
  pointer.addEventListener("change", onChange);
  return () => {
    window.removeEventListener("resize", onChange);
    pointer.removeEventListener("change", onChange);
  };
}

// A plain string, so React can tell whether the screen really changed.
const read = () =>
  `${window.innerWidth}x${window.innerHeight}x${window.matchMedia(COARSE).matches ? 1 : 0}`;

/** "unknown" until the page runs in the browser: the server cannot know the screen. */
export function useDeviceVerdict(): DeviceVerdict | "unknown" {
  const snapshot = useSyncExternalStore(subscribe, read, () => "unknown");
  if (snapshot === "unknown") return "unknown";
  const [width, height, coarse] = snapshot.split("x").map(Number);
  return deviceVerdict({ width, height, coarsePointer: coarse === 1 });
}
