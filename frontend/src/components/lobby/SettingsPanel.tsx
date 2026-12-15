"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Panel } from "@/components/common/Panel";
import { errorText } from "@/lib/errorText";
import { SEATING_LABEL } from "@/lib/settings";
import { api } from "@/services/api";
import type { RoomInfo, SettingsInfo } from "@/types/api";
import { SettingsFields } from "./SettingsFields";

interface Props {
  room: RoomInfo;
  isHost: boolean;
  token: string;
}

/** The host can change the rules before the game and between rounds; everyone else sees them. */
export function SettingsPanel({ room, isHost, token }: Props) {
  if (!isHost) return <ReadOnly settings={room.settings} />;
  // A new key whenever the saved settings change, so the form always starts from what the server has.
  return <HostForm key={JSON.stringify(room.settings)} room={room} token={token} />;
}

function HostForm({ room, token }: { room: RoomInfo; token: string }) {
  const [values, setValues] = useState<SettingsInfo>(room.settings);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const locked = room.state === "PLAYING";
  const changed = JSON.stringify(values) !== JSON.stringify(room.settings);

  async function save() {
    setBusy(true);
    setError("");
    try {
      await api.updateSettings(room.code, token, values);
    } catch (failure) {
      setError(errorText(failure));
    }
    setBusy(false);
  }

  return (
    <Panel title="Game settings">
      <div className="flex flex-col gap-3">
        <SettingsFields values={values} onChange={setValues} disabled={locked} expanded />
        {locked && (
          <p className="text-cream-200">Settings are locked while a round is being played.</p>
        )}
        {error && (
          <p role="alert" className="rounded-lg bg-ruby/20 px-3 py-2 font-semibold text-[#ffb4bc]">
            {error}
          </p>
        )}
        <Button look="secondary" type="button" onClick={save} disabled={busy || locked || !changed}>
          Save settings
        </Button>
      </div>
    </Panel>
  );
}

function ReadOnly({ settings: s }: { settings: SettingsInfo }) {
  const rows: [string, string][] = [
    ["Rounds", String(s.rounds)],
    ["Seating", SEATING_LABEL[s.seating]],
    ["Full circles before Cambio", String(s.minCircles)],
    ["Turn timer", s.turnSeconds === 0 ? "Off" : `${s.turnSeconds} s`],
    ["Start peek", `${s.peekSeconds} s`],
    ["Stack window", `${s.stackSeconds} s`],
    ["Power time", `${s.powerSeconds} s`],
    ["Wrong Cambio call", `+${s.wrongCambioPenalty} points`],
    ["Others after a correct call", `+${s.correctCambioOthersBonus} points`],
    ["Penalty card that cannot be dealt", `+${s.undealtPenaltyPoints} points`],
  ];
  return (
    <Panel title="Game settings">
      <dl className="grid gap-x-6 gap-y-2 sm:grid-cols-2">
        {rows.map(([label, value]) => (
          <div key={label} className="flex justify-between gap-3 border-b border-white/10 pb-1">
            <dt className="text-cream-200">{label}</dt>
            <dd className="font-bold">{value}</dd>
          </div>
        ))}
      </dl>
      <p className="mt-3 text-sm text-cream/70">
        The host can change these before the game starts.
      </p>
    </Panel>
  );
}
