import { ApiError } from "@/services/api";

const TEXT: Record<string, string> = {
  ROOM_NOT_FOUND: "There is no room with that code.",
  ROOM_FULL: "That room is full (8 players).",
  NAME_TAKEN: "Someone in that room already uses this name. Pick another.",
  GAME_ALREADY_STARTED: "That game has already started.",
  ROOM_LOCKED: "The host has locked this room, so nobody new can join.",
  VALIDATION_FAILED: "Please check the name: 1 to 20 characters.",
  RATE_LIMITED: "Too many tries. Wait a moment and try again.",
  NETWORK: "Cannot reach the server. Is it running?",
};

/** What to tell the player about a failed request. Never shows internals. */
export function errorText(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === "INVALID_SETTINGS") return error.message;
    return TEXT[error.code] ?? "Something went wrong. Please try again.";
  }
  return "Something went wrong. Please try again.";
}

const COMMAND_TEXT: Record<string, string> = {
  NOT_HOST: "Only the host can do that.",
  NOT_ENOUGH_PLAYERS: "At least 2 players are needed to start.",
  GAME_ALREADY_STARTED: "The game has already started.",
  NOT_YOUR_TURN: "It is not your turn.",
  WRONG_PHASE: "You cannot do that right now.",
  RATE_LIMITED: "Too many messages. Wait a moment.",
  NO_GAME: "There is no game in this room yet.",
};

/** What to tell the player when the server refused one of their game commands. */
export function commandErrorText(code: string): string {
  return COMMAND_TEXT[code] ?? "The server refused that. Please try again.";
}
