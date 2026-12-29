import type { Emote } from "@/types/chat";

/** The fixed quick emotes (R-CHAT-01): the picture everyone sees and the word a screen reader says. */
export const EMOTES: Record<Emote, { picture: string; label: string }> = {
  LAUGH: { picture: "😂", label: "Laughing" },
  WOW: { picture: "😮", label: "Surprised" },
  CRY: { picture: "😭", label: "Crying" },
  ANGRY: { picture: "😡", label: "Angry" },
  CLAP: { picture: "👏", label: "Clapping" },
  THINK: { picture: "🤔", label: "Thinking" },
  FIRE: { picture: "🔥", label: "On fire" },
  SHH: { picture: "🤫", label: "Shush" },
};

/** The small built-in emoji set for typing into a message: no library needed. */
export const EMOJI = [..."😀😂😅😉😊😍😎🤔😮😢😭😡🤯😴🥳🤫👍👎👏🙏💪👀🔥🎉💀🃏♠️♥️"].filter(
  (c) => c !== "\uFE0F",
);
