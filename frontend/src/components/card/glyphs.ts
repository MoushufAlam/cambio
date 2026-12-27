// Our own rounded numbers and letters, drawn as lines in a 20 by 30 box. Cards use paths instead of text so
// that nothing in a card is readable as words in the page, and they look the same on every computer.
export const GLYPHS: Record<string, { d: string; width: number }> = {
  ACE: { d: "M2 28L10 2l8 26M5.5 19h9", width: 20 },
  TWO: { d: "M3 8C3 0 17 0 17 8c0 7-14 13-14 20h14", width: 20 },
  THREE: { d: "M3 2h13L9 12c12-1 11 16 1 16-4 0-6-2-7-4", width: 20 },
  FOUR: { d: "M13 28V2L2 20h16", width: 20 },
  FIVE: { d: "M16 2H4L3 13c17-5 18 15 6 15-3 0-5-1-6-3", width: 20 },
  SIX: { d: "M15 2C6 8 3 14 3 20c0 11 14 11 14 0 0-9-11-9-14-2", width: 20 },
  SEVEN: { d: "M2 2h16L7 28", width: 20 },
  EIGHT: { d: "M10 2C2 2 2 14 10 14s8-12 0-12M10 14C0 14 0 28 10 28s10-14 0-14", width: 20 },
  NINE: { d: "M17 12c-3 7-14 7-14-2 0-11 14-11 14 0 0 6-3 12-11 18", width: 20 },
  TEN: { d: "M2 6l5-4v26M20 2c-10 0-10 26 0 26s10-26 0-26", width: 28 },
  JACK: { d: "M15 2v18c0 11-12 11-12 1", width: 20 },
  QUEEN: { d: "M10 2C0 2 0 27 10 27s10-25 0-25M12 20l7 9", width: 20 },
  KING: { d: "M3 2v26M17 2L3 17M8 12l9 16", width: 20 },
};
