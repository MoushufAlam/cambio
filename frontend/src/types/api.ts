// Wire types: they mirror the backend's records in com.cambio.room.dto. Change both together.

export interface SettingsInfo {
  rounds: number;
  minCircles: number;
  peekSeconds: number;
  stackSeconds: number;
  powerSeconds: number;
  turnSeconds: number;
  wrongCambioPenalty: number;
  correctCambioOthersBonus: number;
  undealtPenaltyPoints: number;
}

/** Every field is optional except rounds when creating; a missing one keeps its default. */
export type SettingsRequest = Partial<SettingsInfo>;

export interface PlayerInfo {
  playerId: string;
  name: string;
  host: boolean;
  connected: boolean;
}

export type RoomState = "LOBBY" | "PLAYING" | "BETWEEN_ROUNDS";

export interface RoomInfo {
  code: string;
  version: number;
  state: RoomState;
  hostId: string | null;
  capacity: number;
  players: PlayerInfo[];
  settings: SettingsInfo;
}

/** The only response that carries the secret token. */
export interface RoomAccess {
  code: string;
  playerId: string;
  token: string;
}

/** The error body (RFC 9457 problem details) with the stable code. */
export interface ApiProblem {
  status: number;
  detail?: string;
  code: string;
  errors?: string[];
}
