"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import type { RoomInfo } from "@/types/api";

/** The host can lock the room so that nobody new gets in (R-ROOM-10); everyone can see that it is locked. */
export function LockBar({
  room,
  isHost,
  token,
}: {
  room: RoomInfo;
  isHost: boolean;
  token: string;
}) {
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function toggle() {
    setBusy(true);
    setError("");
    try {
      await api.setLocked(room.code, token, !room.locked);
    } catch (failure) {
      setError(errorText(failure));
    }
    setBusy(false);
  }

  return (
    <div className="flex flex-col items-center gap-2">
      {room.locked && (
        <p className="rounded-full bg-black/30 px-4 py-1 font-bold text-gold-300">
          This room is locked: nobody new can join.
        </p>
      )}
      {isHost && (
        <Button
          look="secondary"
          type="button"
          onClick={toggle}
          disabled={busy}
          className="text-base"
        >
          {room.locked ? "Unlock room" : "Lock room"}
        </Button>
      )}
      {error && (
        <p role="alert" className="rounded-lg bg-ruby/20 px-3 py-2 font-semibold text-[#ffb4bc]">
          {error}
        </p>
      )}
    </div>
  );
}
