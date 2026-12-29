import type { SettingsInfo } from "@/types/api";

/** What the form starts with. Only a hint: the server owns the defaults and checks every value. */
export const DEFAULT_SETTINGS: SettingsInfo = {
  rounds: 3,
  minCircles: 1,
  seating: "RANDOM_START",
  turnSeconds: 60,
  peekSeconds: 8,
  stackSeconds: 5,
  powerSeconds: 12,
  wrongCambioPenalty: 20,
  correctCambioOthersBonus: 10,
  undealtPenaltyPoints: 50,
  reconnectSeconds: 60,
  viewSeconds: 10,
  lookSeconds: 5,
  flashSeconds: 3,
};

export const SEATING_LABEL = {
  RANDOM_START: "Drawn by lot when the game starts",
  RANDOM_EACH_ROUND: "Drawn again every round",
  JOIN_ORDER: "In the order people joined",
} as const;
