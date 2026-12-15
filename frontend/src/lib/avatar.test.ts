import { describe, expect, it } from "vitest";
import { avatarColor, initials } from "./avatar";

describe("avatar", () => {
  it("gives the 8 seats at a table 8 different colours, and wraps round after that", () => {
    const colours = Array.from({ length: 8 }, (_, i) => avatarColor(i));
    expect(new Set(colours).size).toBe(8);
    expect(avatarColor(8)).toBe(avatarColor(0));
    expect(avatarColor(-1)).toBe(avatarColor(7));
  });

  it("takes initials from one or two words and copes with odd names", () => {
    expect(initials("Asha")).toBe("AS");
    expect(initials("ravi kumar")).toBe("RK");
    expect(initials("  Mary Jane Watson ")).toBe("MJ");
    expect(initials("X")).toBe("X");
    expect(initials("   ")).toBe("?");
  });
});
