import { beforeEach, describe, expect, it, vi } from "vitest";
import { DEFAULT_LOOK, readLook, saveLook, subscribeLook } from "./look";

beforeEach(() => window.localStorage.clear());

describe("D-061 my own look", () => {
  it("starts with Candy, matching backs and a green table", () => {
    expect(readLook()).toEqual(DEFAULT_LOOK);
  });

  it("remembers what I chose and tells the page", () => {
    const heard = vi.fn();
    const stop = subscribeLook(heard);
    saveLook({ cards: "neon", back: "classic", table: "blue" });
    expect(heard).toHaveBeenCalledTimes(1);
    expect(readLook()).toEqual({ cards: "neon", back: "classic", table: "blue" });
    stop();
    saveLook(DEFAULT_LOOK);
    expect(heard).toHaveBeenCalledTimes(1);
  });

  it("falls back to the default for anything damaged or unknown", () => {
    window.localStorage.setItem("cambio.look", "{not json");
    expect(readLook()).toEqual(DEFAULT_LOOK);
    window.localStorage.setItem(
      "cambio.look",
      JSON.stringify({ cards: "toString", back: 3, table: "blue" }),
    );
    expect(readLook()).toEqual({ ...DEFAULT_LOOK, table: "blue" });
  });
});
