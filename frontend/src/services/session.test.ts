import { describe, expect, it } from "vitest";
import { clearSession, loadSession, saveSession } from "./session";

describe("session storage", () => {
  it("R-ROOM-04 remembers who I am in a room, whatever the case of the code", () => {
    saveSession({ code: "ABCDE", playerId: "p_1", token: "t" });

    expect(loadSession("abcde")).toEqual({ code: "ABCDE", playerId: "p_1", token: "t" });
    expect(loadSession("ZZZZZ")).toBeNull();
  });

  it("a damaged or incomplete entry counts as no session", () => {
    window.localStorage.setItem("cambio.session.ABCDE", "{not json");
    expect(loadSession("ABCDE")).toBeNull();
    window.localStorage.setItem("cambio.session.ABCDE", JSON.stringify({ code: "ABCDE" }));
    expect(loadSession("ABCDE")).toBeNull();
  });

  it("clears a session", () => {
    saveSession({ code: "ABCDE", playerId: "p_1", token: "t" });
    clearSession("ABCDE");
    expect(loadSession("ABCDE")).toBeNull();
  });
});
