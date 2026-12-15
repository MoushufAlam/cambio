"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Field, inputClass } from "@/components/common/Field";
import { Panel } from "@/components/common/Panel";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { useEnterRoom } from "./useJoinedRoom";

/** Opening an invite link without being in the room: ask for a name and join. */
export function JoinInline({ code }: { code: string }) {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      enterRoom(await api.joinRoom(code, name));
    } catch (failure) {
      setError(errorText(failure));
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} aria-label="Join this room" className="w-full max-w-md">
      <Panel title={`Join room ${code}`}>
        <div className="flex flex-col gap-3">
          <Field label="Your name">
            <input
              className={inputClass}
              value={name}
              maxLength={20}
              onChange={(e) => setName(e.target.value)}
            />
          </Field>
          {error && (
            <p
              role="alert"
              className="rounded-lg bg-ruby/20 px-3 py-2 font-semibold text-[#ffb4bc]"
            >
              {error}
            </p>
          )}
          <Button look="light" disabled={busy}>
            Join room
          </Button>
        </div>
      </Panel>
    </form>
  );
}
