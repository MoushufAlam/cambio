"use client";

import { Button } from "@/components/common/Button";
import { useConfirm } from "@/hooks/useConfirm";

/**
 * Leaving a room that is still gathering is one click; leaving a game that has started is for good, so it
 * asks first. "Step away" in the game is the way to take a break and come back.
 */
export function LeaveButton({
  started,
  disabled,
  onLeave,
}: {
  started: boolean;
  disabled: boolean;
  onLeave: () => void;
}) {
  const { asking, click } = useConfirm(onLeave, 4000);
  return (
    <Button
      look="ghost"
      type="button"
      disabled={disabled}
      onClick={started ? click : onLeave}
      className="rounded-full border-2 border-cream/40 px-4 py-1 text-base hover:bg-white/10"
    >
      {started && asking ? "Really leave? You cannot rejoin" : "Leave room"}
    </Button>
  );
}
