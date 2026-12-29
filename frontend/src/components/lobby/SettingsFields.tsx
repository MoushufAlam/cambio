"use client";

import { Field, inputClass } from "@/components/common/Field";
import { DEFAULT_SETTINGS, SEATING_LABEL } from "@/lib/settings";
import { TIMERS } from "@/lib/timers";
import type { Seating, SettingsInfo } from "@/types/api";

type NumberKey = {
  [K in keyof SettingsInfo]: SettingsInfo[K] extends number ? K : never;
}[keyof SettingsInfo];

// The server checks every value; the min and max here only help the person typing.
const EXTRA: { key: NumberKey; label: string; min: number; max?: number }[] = [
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
        <summary className="min-h-11 cursor-pointer content-center font-bold text-cream-200">
          Timers and more settings
        </summary>
        <fieldset className="rounded-xl bg-black/20 px-3 py-2">
          <legend className="float-left mb-1 w-full font-bold text-cream-200">
            Timers, in seconds
          </legend>
          <div className="clear-left grid gap-3 sm:grid-cols-2">
            {TIMERS.map((t) => (
              <Field
                key={t.key}
                label={`${t.label}, seconds (${t.max ? `${t.min} to ${t.max}` : "0 = off"})`}
              >
                <input
                  className={inputClass}
                  type="number"
                  min={t.min}
                  max={t.max}
                  disabled={disabled}
                  value={values[t.key]}
                  onChange={(e) => set(t.key, Number(e.target.value))}
                />
              </Field>
            ))}
          </div>
          <p className="mt-2 text-sm text-cream/70">
            Defaults: {TIMERS.map((t) => `${t.label} ${DEFAULT_SETTINGS[t.key]}`).join(" · ")}
          </p>
          {!disabled && (
            <button
              type="button"
              className="mt-2 min-h-11 font-bold underline"
              onClick={() =>
                onChange({
                  ...values,
                  ...Object.fromEntries(TIMERS.map((t) => [t.key, DEFAULT_SETTINGS[t.key]])),
                })
              }
            >
              Use the default timers
            </button>
          )}
        </fieldset>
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
