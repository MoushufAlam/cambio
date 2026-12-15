import { describe, expect, it } from "vitest";
import { ApiError } from "@/services/api";
import { errorText } from "./errorText";

describe("errorText", () => {
  it("gives a plain sentence for each known code", () => {
    expect(errorText(new ApiError(404, "ROOM_NOT_FOUND", "x"))).toMatch(/no room/);
    expect(errorText(new ApiError(409, "ROOM_FULL", "x"))).toMatch(/full/);
    expect(errorText(new ApiError(409, "NAME_TAKEN", "x"))).toMatch(/already uses/);
    expect(errorText(new ApiError(0, "NETWORK", "x"))).toMatch(/Cannot reach/);
  });

  it("shows the server's reason for invalid settings, and nothing internal otherwise", () => {
    expect(errorText(new ApiError(400, "INVALID_SETTINGS", "peekSeconds must be 3 to 15"))).toBe(
      "peekSeconds must be 3 to 15",
    );
    expect(errorText(new ApiError(500, "INTERNAL_ERROR", "stack trace here"))).not.toMatch(/stack/);
    expect(errorText(new Error("boom"))).toMatch(/Something went wrong/);
  });
});
