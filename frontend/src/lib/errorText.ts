import { ApiError } from "@/services/api";

const TEXT: Record<string, string> = {
  ROOM_NOT_FOUND: "There is no room with that code.",
  ROOM_FULL: "That room is full (8 players).",
  NAME_TAKEN: "Someone in that room already uses this name. Pick another.",
  GAME_ALREADY_STARTED: "That game has already started.",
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
