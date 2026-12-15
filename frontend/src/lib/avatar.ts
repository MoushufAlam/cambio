// A friendly colour and two letters for each player.

const COLORS = [
  "#ef476f",
  "#f78c6b",
  "#ffd166",
  "#06d6a0",
  "#118ab2",
  "#9b5de5",
  "#f15bb5",
  "#00bbf9",
];

/** One colour per seat in the room's list, so two people at the same table never share a colour (8 seats, 8 colours). */
export function avatarColor(seatIndex: number): string {
  return COLORS[((seatIndex % COLORS.length) + COLORS.length) % COLORS.length];
}

/** Up to two capital letters: the first letters of the first two words, or the first two letters of one word. */
export function initials(name: string): string {
  const words = name.trim().split(/\s+/).filter(Boolean);
  if (words.length === 0) return "?";
  const letters = words.length > 1 ? words[0][0] + words[1][0] : words[0].slice(0, 2);
  return letters.toUpperCase();
}
