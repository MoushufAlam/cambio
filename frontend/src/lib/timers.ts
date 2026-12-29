import type { SettingsInfo } from "@/types/api";

export type TimerKey =
  | "turnSeconds"
  | "stackSeconds"
  | "powerSeconds"
  | "peekSeconds"
  | "viewSeconds"
  | "lookSeconds"
  | "flashSeconds"
  | "reconnectSeconds";

/** Every time the host can choose. The limits only help the person typing: the server checks each value. */
export const TIMERS: {
  key: TimerKey & keyof SettingsInfo;
  label: string;
  min: number;
  max?: number;
}[] = [
  { key: "turnSeconds", label: "Turn timer", min: 0 },
  { key: "stackSeconds", label: "Stack window", min: 3, max: 10 },
  { key: "powerSeconds", label: "Power time", min: 5, max: 30 },
  { key: "peekSeconds", label: "Start peek", min: 3, max: 15 },
  { key: "viewSeconds", label: "See a card (Queen, Jack, Ace)", min: 3, max: 20 },
  { key: "lookSeconds", label: "Wait after a Jack", min: 3, max: 20 },
  { key: "flashSeconds", label: "Show a wrong stack", min: 2, max: 10 },
  { key: "reconnectSeconds", label: "Time to come back after a disconnect", min: 30, max: 600 },
];
