import { describe, expect, it } from "vitest";
import { clearSession, loadSession, saveSession, listSessions } from "./session";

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

  it("R-ROOM-04 lists exactly my rooms and ignores anything else in the browser storage", () => {
    saveSession({ code: "AAAAA", playerId: "p_0", token: "t1" });
    saveSession({ code: "BBBBB", playerId: "p_1", token: "t2" });
    // Another key that would look like a room if its first 15 characters were simply cut off.
    window.localStorage.setItem("xxxxxxxxxxxxxxxAAAAA", "not a session");
    window.localStorage.setItem(
      "something-else",
      JSON.stringify({ code: "CCCCC", playerId: "p", token: "t" }),
    );

    expect(
      listSessions()
        .map((s) => s.code)
        .sort(),
    ).toEqual(["AAAAA", "BBBBB"]);
  });
});
