"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Field, inputClass } from "@/components/common/Field";
import { Panel } from "@/components/common/Panel";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import type { Seating, SettingsRequest } from "@/types/api";
import { useEnterRoom } from "./useJoinedRoom";

// The server checks every value; the min and max here only help the person typing.
const FIELDS = [
  { key: "turnSeconds", label: "Turn timer, seconds (0 = off)", value: 60, min: 0 },
  { key: "peekSeconds", label: "Start peek, seconds (3 to 15)", value: 8, min: 3, max: 15 },
  { key: "stackSeconds", label: "Stack window, seconds (3 to 10)", value: 5, min: 3, max: 10 },
  { key: "powerSeconds", label: "Power time, seconds (5 to 30)", value: 12, min: 5, max: 30 },
] as const;

const SEATING: { value: Seating; label: string }[] = [
  { value: "RANDOM_START", label: "Drawn by lot when the game starts" },
  { value: "RANDOM_EACH_ROUND", label: "Drawn again every round" },
  { value: "JOIN_ORDER", label: "In the order people joined" },
];

export function CreateRoomForm() {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [rounds, setRounds] = useState(3);
  const [minCircles, setMinCircles] = useState(1);
  const [seating, setSeating] = useState<Seating>("RANDOM_START");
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
      const settings: SettingsRequest = { rounds, minCircles, seating, ...extra };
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
          <div className="grid gap-3 sm:grid-cols-[1fr_8rem]">
            <Field label="Your name">
              <input
                className={inputClass}
                value={name}
                maxLength={20}
                onChange={(e) => setName(e.target.value)}
              />
            </Field>
            <Field label="Number of rounds">
              <input
                className={inputClass}
                type="number"
                min={1}
                value={rounds}
                onChange={(e) => setRounds(Number(e.target.value))}
              />
            </Field>
          </div>
          <details className="rounded-xl bg-black/20 px-3 py-2">
            <summary className="cursor-pointer font-bold text-cream-200">More settings</summary>
            <div className="mt-3 grid gap-3 sm:grid-cols-2">
              <Field label="Seating">
                <select
                  className={inputClass}
                  value={seating}
                  onChange={(e) => setSeating(e.target.value as Seating)}
                >
                  {SEATING.map((s) => (
                    <option key={s.value} value={s.value}>
                      {s.label}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Full circles before Cambio may be called">
                <select
                  className={inputClass}
                  value={minCircles}
                  onChange={(e) => setMinCircles(Number(e.target.value))}
                >
                  <option value={1}>1</option>
                  <option value={2}>2</option>
                </select>
              </Field>
              {FIELDS.map((f) => (
                <Field key={f.key} label={f.label}>
                  <input
                    className={inputClass}
                    type="number"
                    min={f.min}
                    max={"max" in f ? f.max : undefined}
                    value={extra[f.key]}
                    onChange={(e) => setExtra({ ...extra, [f.key]: Number(e.target.value) })}
                  />
                </Field>
              ))}
            </div>
          </details>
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
