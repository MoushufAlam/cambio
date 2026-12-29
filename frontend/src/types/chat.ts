/** Mirrors the backend chat DTOs. */
export type Emote = "LAUGH" | "WOW" | "CRY" | "ANGRY" | "CLAP" | "THINK" | "FIRE" | "SHH";

export interface ChatEntry {
  id: number;
  playerId: string;
  name: string;
  /** A text or an emote, never both; the other is null. */
  text: string | null;
  emote: Emote | null;
  atEpochMs: number;
}

export interface ChatHistory {
  messages: ChatEntry[];
}

export interface ChatError {
  commandId: string | null;
  code: string;
}

export type ChatSay = { text: string } | { emote: Emote };
