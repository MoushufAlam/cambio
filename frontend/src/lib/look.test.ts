import { beforeEach, describe, expect, it, vi } from "vitest";
import { DEFAULT_LOOK, readLook, saveLook, subscribeLook } from "./look";

beforeEach(() => window.localStorage.clear());

describe("D-061 my own look", () => {
  it("starts with Candy and a green table", () => {
    expect(readLook()).toEqual(DEFAULT_LOOK);
  });

  it("D-067 the back cannot be chosen separately: an old stored back is ignored", () => {
    window.localStorage.setItem("cambio.look", JSON.stringify({ cards: "neon", back: "pixel" }));
    expect(readLook()).toEqual({ ...DEFAULT_LOOK, cards: "neon" });
  });

  it("remembers what I chose and tells the page", () => {
    const heard = vi.fn();
    const stop = subscribeLook(heard);
    saveLook({ cards: "neon", table: "blue", movement: "calm" });
    expect(heard).toHaveBeenCalledTimes(1);
    expect(readLook()).toEqual({ cards: "neon", table: "blue", movement: "calm" });
    stop();
    saveLook(DEFAULT_LOOK);
    expect(heard).toHaveBeenCalledTimes(1);
  });

  it("a table that no longer exists (Party, D-065) falls back to the default", () => {
    window.localStorage.setItem("cambio.look", JSON.stringify({ cards: "neon", table: "party" }));
    expect(readLook()).toEqual({ ...DEFAULT_LOOK, cards: "neon" });
  });

  it("falls back to the default for anything damaged or unknown", () => {
    window.localStorage.setItem("cambio.look", "{not json");
    expect(readLook()).toEqual(DEFAULT_LOOK);
    window.localStorage.setItem(
      "cambio.look",
      JSON.stringify({ cards: "toString", table: "blue", movement: "calm" }),
    );
    expect(readLook()).toEqual({ ...DEFAULT_LOOK, table: "blue", movement: "calm" });
  });
});
