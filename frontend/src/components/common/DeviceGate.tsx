"use client";

import type { ReactNode } from "react";
import { useDeviceVerdict } from "./useDeviceVerdict";

/** Shows a block message on phone-size screens (R-ROOM-07), the page otherwise. Re-checks when the window changes. */
export function DeviceGate({ children }: { children: ReactNode }) {
  const verdict = useDeviceVerdict();
  if (verdict === "unknown") return <div aria-busy="true" className="min-h-screen" />;
  if (verdict === "too-small") {
    return (
      <main
        data-testid="device-block"
        className="flex min-h-screen flex-col items-center justify-center gap-3 p-8 text-center"
      >
        <h1 className="text-2xl font-bold">Cambio needs a bigger screen</h1>
        <p className="max-w-md">
          Please open this page on a laptop or a tablet. If you are on a computer, make the window
          wider.
        </p>
      </main>
    );
  }
  return <>{children}</>;
}
