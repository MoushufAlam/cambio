"use client";

import { useState, type FormEvent } from "react";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import type { SettingsRequest } from "@/types/api";
import { useEnterRoom } from "./useJoinedRoom";

// The server checks every value; the min and max here only help the person typing.
const FIELDS = [
  { key: "turnSeconds", label: "Turn timer, seconds (0 = off)", value: 60, min: 0 },
  { key: "peekSeconds", label: "Start peek, seconds (3 to 15)", value: 8, min: 3, max: 15 },
  { key: "stackSeconds", label: "Stack window, seconds (3 to 10)", value: 5, min: 3, max: 10 },
  { key: "powerSeconds", label: "Power time, seconds (5 to 30)", value: 12, min: 5, max: 30 },
] as const;

export function CreateRoomForm() {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [rounds, setRounds] = useState(3);
  const [minCircles, setMinCircles] = useState(1);
  const [extra, setExtra] = useState<Record<string, number>>(
    Object.fromEntries(FIELDS.map((f) => [f.key, f.value])),
  );
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const settings: SettingsRequest = { rounds, minCircles, ...extra };
      enterRoom(await api.createRoom(name, settings));
    } catch (failure) {
      setError(errorText(failure));
      setBusy(false);
    }
  }

  return (
    <form
      onSubmit={submit}
      className="flex flex-col gap-3 rounded border p-4"
      aria-label="Create a room"
    >
      <h2 className="text-xl font-semibold">Create a room</h2>
      <label className="flex flex-col">
        Your name
        <input
          className="rounded border p-2"
          value={name}
          maxLength={20}
          onChange={(e) => setName(e.target.value)}
        />
      </label>
      <label className="flex flex-col">
        Number of rounds
        <input
          className="rounded border p-2"
          type="number"
          min={1}
          value={rounds}
          onChange={(e) => setRounds(Number(e.target.value))}
        />
      </label>
      <details>
        <summary className="cursor-pointer">More settings</summary>
        <div className="mt-2 flex flex-col gap-2">
          <label className="flex flex-col">
            Full circles before Cambio may be called
            <select
              className="rounded border p-2"
              value={minCircles}
              onChange={(e) => setMinCircles(Number(e.target.value))}
            >
              <option value={1}>1</option>
              <option value={2}>2</option>
            </select>
          </label>
          {FIELDS.map((f) => (
            <label key={f.key} className="flex flex-col">
              {f.label}
              <input
                className="rounded border p-2"
                type="number"
                min={f.min}
                max={"max" in f ? f.max : undefined}
                value={extra[f.key]}
                onChange={(e) => setExtra({ ...extra, [f.key]: Number(e.target.value) })}
              />
            </label>
          ))}
        </div>
      </details>
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      <button className="rounded bg-green-700 p-2 text-white disabled:opacity-50" disabled={busy}>
        Create room
      </button>
    </form>
  );
}
