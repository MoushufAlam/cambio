// Where each player sits on the screen. I am at the bottom; turns go clockwise (R-SETUP-06), so the player
// after me is on my left, then across the top from left to right, then down the right side.

export interface Place {
  side: "bottom" | "left" | "top" | "right";
  column: string;
  row: string;
}

// How many opponents sit left, top and right, by the number of opponents (R-SETUP-02: up to 8 players).
const SPLIT: Record<number, [number, number, number]> = {
  0: [0, 0, 0],
  1: [0, 1, 0],
  2: [1, 0, 1],
  3: [1, 1, 1],
  4: [1, 2, 1],
  5: [1, 3, 1],
  6: [2, 2, 2],
  7: [2, 3, 2],
};

const TOP_COLUMNS: Record<number, string[]> = { 1: ["2"], 2: ["1", "3"], 3: ["1", "2", "3"] };

/** One place per player, in the same order as the seats. */
export function seatPlaces(count: number, myIndex: number): Place[] {
  const [left, top, right] = SPLIT[count - 1] ?? [0, 0, 0];
  const places: Place[] = new Array(count);
  const me = myIndex < 0 ? 0 : myIndex;
  places[me] = { side: "bottom", column: "1 / -1", row: "4" };
  for (let step = 1; step < count; step++) {
    const index = (me + step) % count;
    let n = step - 1;
    if (n < left) {
      // bottom to top
      places[index] = { side: "left", column: "1", row: left === 1 ? "2 / span 2" : String(3 - n) };
    } else if ((n -= left) < top) {
      places[index] = { side: "top", column: TOP_COLUMNS[top][n], row: "1" };
    } else {
      n -= top;
      places[index] = {
        side: "right",
        column: "3",
        row: right === 1 ? "2 / span 2" : String(2 + n),
      };
    }
  }
  return places;
}
