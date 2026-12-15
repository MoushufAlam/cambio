"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Field, inputClass } from "@/components/common/Field";
import { Panel } from "@/components/common/Panel";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { useEnterRoom } from "./useJoinedRoom";

export function JoinRoomForm() {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      enterRoom(await api.joinRoom(code.trim().toUpperCase(), name));
    } catch (failure) {
      setError(errorText(failure));
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} aria-label="Join a room">
      <Panel title="Join a room">
        <div className="flex flex-col gap-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Your name">
              <input
                className={inputClass}
                value={name}
                maxLength={20}
                onChange={(e) => setName(e.target.value)}
              />
            </Field>
            <Field label="Room code">
              <input
                className={`${inputClass} font-mono uppercase tracking-[0.3em]`}
                value={code}
                autoCapitalize="characters"
                autoComplete="off"
                placeholder="ABCDE"
                onChange={(e) => setCode(e.target.value.replace(/\s/g, ""))}
              />
            </Field>
          </div>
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
