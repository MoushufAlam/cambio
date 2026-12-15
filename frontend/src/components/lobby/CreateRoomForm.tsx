"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Field, inputClass } from "@/components/common/Field";
import { Panel } from "@/components/common/Panel";
import { errorText } from "@/lib/errorText";
import { DEFAULT_SETTINGS } from "@/lib/settings";
import { api } from "@/services/api";
import { SettingsFields } from "./SettingsFields";
import { useEnterRoom } from "./useJoinedRoom";

export function CreateRoomForm() {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [settings, setSettings] = useState(DEFAULT_SETTINGS);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      enterRoom(await api.createRoom(name, settings));
    } catch (failure) {
      setError(errorText(failure));
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} aria-label="Create a room">
      <Panel title="Play with friends">
        <div className="flex flex-col gap-3">
          <Field label="Your name">
            <input
              className={inputClass}
              value={name}
              maxLength={20}
              onChange={(e) => setName(e.target.value)}
            />
          </Field>
          <SettingsFields values={settings} onChange={setSettings} />
          {error && (
            <p
              role="alert"
              className="rounded-lg bg-ruby/20 px-3 py-2 font-semibold text-[#ffb4bc]"
            >
              {error}
            </p>
          )}
          <Button disabled={busy}>Create room</Button>
        </div>
      </Panel>
    </form>
  );
}
