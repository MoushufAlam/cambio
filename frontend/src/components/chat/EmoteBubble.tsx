import { EMOTES } from "@/lib/emotes";
import type { Emote } from "@/types/chat";

export type Emotes = Record<string, { id: number; emote: Emote }>;

/** A quick emote floating over its sender's seat. Laid on top: it takes no room, so nothing shifts. */
export function EmoteBubble({ shown }: { shown?: { id: number; emote: Emote } }) {
  if (!shown) return null;
  const { picture, label } = EMOTES[shown.emote];
  return (
    <span key={shown.id} role="img" aria-label={label} className="emote">
      {picture}
    </span>
  );
}
