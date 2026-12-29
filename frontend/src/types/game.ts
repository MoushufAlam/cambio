// Wire types for playing: they mirror the backend records in com.cambio.game.dto. Change both together.
// A face-down slot has no card field at all: the server cannot send one (R-SEC-02).

import type { RoomInfo } from "./api";

export interface CardView {
  rank: string;
  suit: string;
}

export interface SlotView {
  slot: number;
  state: "FACE_DOWN" | "EMPTY";
}

export interface SeatView {
  playerId: string;
  left: boolean;
  away: boolean;
  slots: SlotView[];
}

/** A card the viewer may see until the expiry; the page must delete it then (CLAUDE.md section 5). */
export interface RevealView {
  ownerId: string;
  slot: number;
  card: CardView;
  expiresAtEpochMs: number;
}

export interface PlayerResultView {
  playerId: string;
  left: boolean;
  slots: { slot: number; card: CardView }[];
  total: number;
  adjustment: number;
  roundScore: number;
  cumulativeScore: number;
}

export interface RoundResultView {
  roundNumber: number;
  callerId: string;
  cause: "CALLED" | "EMPTY_HAND";
  callerCorrect: boolean;
  players: PlayerResultView[];
}

export interface StandingView {
  playerId: string;
  cumulativeScore: number;
  rank: number;
  left: boolean;
  winner: boolean;
}

export interface PlayerView {
  version: number;
  viewerId: string;
  phase:
    | "PEEK"
    | "TURN_START"
    | "AWAITING_PLACEMENT"
    | "AWAITING_POWER"
    | "STACK_WINDOW"
    | "ROUND_OVER"
    | "GAME_OVER";
  round: number;
  currentPlayerId: string;
  drawPileSize: number;
  discardSize: number;
  discardTop: CardView | null;
  seats: SeatView[];
  scores: { playerId: string; cumulativeScore: number }[];
  /** Not stackable: the short look time after a Jack (D-071). */
  stackWindow: { id: number; rank: string; stackable: boolean } | null;
  pendingPower: {
    rank: string;
    playerId: string;
    viewedPlayerId: string | null;
    viewedSlot: number;
  } | null;
  heldCard: { card: CardView; fromDiscard: boolean } | null;
  reveals: RevealView[];
  lastRound: RoundResultView | null;
  standings: StandingView[] | null;
  /** The commands this player may send now. The page only mirrors it; the server decides (H3). */
  allowedActions: string[];
}

export interface GameViewMessage {
  view: PlayerView;
  names: Record<string, string>;
  waitEndsAtEpochMs: number | null;
  serverTimeEpochMs: number;
  /** Players whose connection dropped, and when the table stops waiting for them. */
  absentUntilEpochMs: Record<string, number>;
  /** What happened to get here, so the move and its animation arrive together (B-0011). */
  events: GameEvent[];
}

export interface GameEvent {
  type: string;
  data: Record<string, string>;
}

export interface GameEventsMessage {
  type: "GAME_EVENTS";
  version: number;
  events: GameEvent[];
}

/** A lobby change: the whole public room afterwards, so a missed message heals itself. */
export interface RoomEvent {
  type:
    | "PLAYER_JOINED"
    | "PLAYER_LEFT"
    | "HOST_CHANGED"
    | "SETTINGS_CHANGED"
    | "PLAYER_CONNECTED"
    | "PLAYER_DISCONNECTED"
    | "STATE_CHANGED"
    | "LOCK_CHANGED";
  playerId: string;
  room: RoomInfo;
}

/** Sent only to the player whose command was refused. */
export interface CommandError {
  commandId: string | null;
  code: string;
}

export type CommandType =
  | "START_GAME"
  | "NEXT_ROUND"
  | "DRAW_DECK"
  | "TAKE_DISCARD"
  | "DISCARD"
  | "CALL_CAMBIO"
  | "SKIP_POWER"
  | "SWAP"
  | "USE_POWER"
  | "STACK"
  | "SCREEN_LEFT"
  | "I_AM_BACK"
  | "HOST_TIMEOUT"
  | "HOST_REMOVE"
  | "HOST_GIVE_TIME"
  | "STEP_AWAY"
  | "SKIP_TURN";

export interface CommandPayload {
  slot?: number;
  targetPlayerId?: string;
  targetSlot?: number;
  windowId?: number;
}
