import { describe, expect, it } from "vitest";
import { seatPlaces } from "./seats";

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
