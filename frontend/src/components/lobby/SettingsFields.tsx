"use client";

import { Field, inputClass } from "@/components/common/Field";
import { SEATING_LABEL } from "@/lib/settings";
import type { Seating, SettingsInfo } from "@/types/api";

type NumberKey = {
  [K in keyof SettingsInfo]: SettingsInfo[K] extends number ? K : never;
}[keyof SettingsInfo];

// The server checks every value; the min and max here only help the person typing.
const EXTRA: { key: NumberKey; label: string; min: number; max?: number }[] = [
  { key: "turnSeconds", label: "Turn timer, seconds (0 = off)", min: 0 },
  { key: "peekSeconds", label: "Start peek, seconds (3 to 15)", min: 3, max: 15 },
  { key: "stackSeconds", label: "Stack window, seconds (3 to 10)", min: 3, max: 10 },
  { key: "powerSeconds", label: "Power time, seconds (5 to 30)", min: 5, max: 30 },
  {
    key: "reconnectSeconds",
    label: "Time to come back after a disconnect, seconds (30 to 600)",
    min: 30,
    max: 600,
  },
  { key: "wrongCambioPenalty", label: "Points added for a wrong Cambio call", min: 0 },
  {
    key: "correctCambioOthersBonus",
    label: "Points added to the others after a correct call",
    min: 0,
  },
  { key: "undealtPenaltyPoints", label: "Points for a penalty card that cannot be dealt", min: 0 },
];

interface Props {
  values: SettingsInfo;
  onChange: (next: SettingsInfo) => void;
  disabled?: boolean;
  /** Show the less common settings without having to open the fold. */
  expanded?: boolean;
}

/** The host's rules. Used when creating a room and again in the lobby. */
export function SettingsFields({ values, onChange, disabled = false, expanded = false }: Props) {
  const set = <K extends keyof SettingsInfo>(key: K, value: SettingsInfo[K]) =>
    onChange({ ...values, [key]: value });

  return (
    <div className="flex flex-col gap-3">
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="Number of rounds">
          <input
            className={inputClass}
            type="number"
            min={1}
            disabled={disabled}
            value={values.rounds}
            onChange={(e) => set("rounds", Number(e.target.value))}
          />
        </Field>
        <Field label="Seating">
          <select
            className={inputClass}
            disabled={disabled}
            value={values.seating}
            onChange={(e) => set("seating", e.target.value as Seating)}
          >
            {(Object.keys(SEATING_LABEL) as Seating[]).map((s) => (
              <option key={s} value={s}>
                {SEATING_LABEL[s]}
              </option>
            ))}
          </select>
        </Field>
      </div>
      <details open={expanded || undefined} className="rounded-xl bg-black/20 px-3 py-2">
        <summary className="cursor-pointer font-bold text-cream-200">More settings</summary>
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          <Field label="Full circles before Cambio may be called">
            <select
              className={inputClass}
              disabled={disabled}
              value={values.minCircles}
              onChange={(e) => set("minCircles", Number(e.target.value))}
            >
              <option value={1}>1</option>
              <option value={2}>2</option>
            </select>
          </Field>
          {EXTRA.map((f) => (
            <Field key={f.key} label={f.label}>
              <input
                className={inputClass}
                type="number"
                min={f.min}
                max={f.max}
                disabled={disabled}
                value={values[f.key]}
                onChange={(e) => set(f.key, Number(e.target.value))}
              />
            </Field>
          ))}
        </div>
      </details>
    </div>
  );
}
