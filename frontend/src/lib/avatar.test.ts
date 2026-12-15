import { describe, expect, it } from "vitest";
import { avatarColor, initials } from "./avatar";

describe("avatar", () => {
  it("gives the same colour to the same player every time, and spreads players across colours", () => {
    expect(avatarColor("p_1a2b3c4d")).toBe(avatarColor("p_1a2b3c4d"));
    const colours = new Set(Array.from({ length: 40 }, (_, i) => avatarColor(`p_${i * 7919}`)));
    expect(colours.size).toBeGreaterThan(4);
  });

  it("takes initials from one or two words and copes with odd names", () => {
    expect(initials("Asha")).toBe("AS");
    expect(initials("ravi kumar")).toBe("RK");
    expect(initials("  Mary Jane Watson ")).toBe("MJ");
    expect(initials("X")).toBe("X");
    expect(initials("   ")).toBe("?");
  });
});
