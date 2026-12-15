import { describe, expect, it } from "vitest";
import { deviceVerdict, MIN_SIDE } from "./deviceGate";

const touch = (width: number, height: number) =>
  deviceVerdict({ width, height, coarsePointer: true });
const mouse = (width: number, height = 800) =>
  deviceVerdict({ width, height, coarsePointer: false });

describe("R-ROOM-07 device gate", () => {
  it("R-ROOM-07 blocks phones, upright and sideways", () => {
    expect(touch(390, 844)).toBe("too-small"); // iPhone 14
    expect(touch(844, 390)).toBe("too-small"); // the same phone turned sideways
    expect(touch(430, 932)).toBe("too-small"); // large phone
    expect(touch(360, 800)).toBe("too-small"); // common Android phone
  });

  it("R-ROOM-07 lets tablets through, upright and sideways, including small ones", () => {
    expect(touch(820, 1180)).toBe("ok"); // iPad Air portrait
    expect(touch(1180, 820)).toBe("ok");
    expect(touch(744, 1133)).toBe("ok"); // iPad mini portrait
    expect(touch(1024, 768)).toBe("ok");
  });

  it("R-ROOM-07 lets laptop windows through and blocks narrow windows", () => {
    expect(mouse(1366, 768)).toBe("ok");
    expect(mouse(1920, 1080)).toBe("ok");
    expect(mouse(600)).toBe("too-small");
  });

  it("R-ROOM-07 the limit is exact: one pixel under is blocked", () => {
    expect(mouse(MIN_SIDE)).toBe("ok");
    expect(mouse(MIN_SIDE - 1)).toBe("too-small");
    expect(touch(MIN_SIDE, 2000)).toBe("ok");
    expect(touch(2000, MIN_SIDE - 1)).toBe("too-small");
  });

  it("R-ROOM-07 a mouse window is judged by width only, a touch device by its shorter side", () => {
    expect(mouse(1200, 300)).toBe("ok");
    expect(touch(1200, 300)).toBe("too-small");
  });
});
