import { describe, expect, it } from "vitest";
import { handCell, seatPlaces } from "./seats";

describe("R-SETUP-06 where players sit on screen", () => {
  it.each([2, 3, 4, 5, 6, 7, 8])(
    "%i players: I am at the bottom and nobody shares a cell",
    (count) => {
      for (let me = 0; me < count; me++) {
        const places = seatPlaces(count, me);
        expect(places).toHaveLength(count);
        expect(places[me].side).toBe("bottom");
        expect(places.filter((p) => p.side === "bottom")).toHaveLength(1);
        const cells = places.map((p) => `${p.column}|${p.row}`);
        expect(new Set(cells).size).toBe(count);
      }
    },
  );

  it("R-SETUP-06 goes clockwise from me: left side upwards, across the top, then down the right", () => {
    const places = seatPlaces(8, 0);
    expect(places.map((p) => p.side)).toEqual([
      "bottom",
      "left",
      "left",
      "top",
      "top",
      "top",
      "right",
      "right",
    ]);
    expect([places[1].row, places[2].row]).toEqual(["3", "2"]);
    expect([places[3].column, places[4].column, places[5].column]).toEqual(["1", "2", "3"]);
    expect([places[6].row, places[7].row]).toEqual(["2", "3"]);
  });

  it("R-SETUP-06 the order is counted from my own seat, wherever it is in the list", () => {
    const places = seatPlaces(4, 2);
    expect([places[3].side, places[0].side, places[1].side]).toEqual(["left", "top", "right"]);
  });
});

describe("R-SETUP-03 R-PEEK-02 how a hand is laid out", () => {
  it("R-PEEK-02 slots 1 and 2, the ones I peek at, are the bottom row; 3, 4 and 5 are above them", () => {
    expect([1, 2].map((slot) => handCell(slot).row)).toEqual([2, 2]);
    expect([3, 4, 5].map((slot) => handCell(slot).row)).toEqual([1, 1, 1]);
    // The bottom two sit centred under the top three (columns are half a card wide).
    expect([3, 4, 5].map((slot) => handCell(slot).column)).toEqual([1, 3, 5]);
    expect([1, 2].map((slot) => handCell(slot).column)).toEqual([2, 4]);
  });

  it("R-TURN-07 penalty cards are added to the right and never move the first five or cover each other", () => {
    expect([6, 7, 8, 9].map((slot) => handCell(slot).row)).toEqual([2, 1, 2, 1]);
    const cells = Array.from({ length: 16 }, (_, i) => handCell(i + 1));
    for (const [i, a] of cells.entries()) {
      for (const b of cells.slice(i + 1)) {
        if (a.row === b.row) expect(Math.abs(a.column - b.column)).toBeGreaterThanOrEqual(2);
      }
    }
  });
});
