"use client";

import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { devPagesEnabled } from "@/components/dev/enabled";
import { useDeviceVerdict } from "./useDeviceVerdict";

/** Shows a block message on phone-size screens (R-ROOM-07), the page otherwise. Re-checks when the window changes. */
export function DeviceGate({ children }: { children: ReactNode }) {
  const verdict = useDeviceVerdict();
  // The phone layout preview is the one page a phone may open, and only where dev pages exist. It has made-up
  // data and nothing to do with a real game; real rooms stay blocked on phones (R-ROOM-07).
  const preview = usePathname()?.startsWith("/dev/phone") && devPagesEnabled();
  if (preview) return <>{children}</>;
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
