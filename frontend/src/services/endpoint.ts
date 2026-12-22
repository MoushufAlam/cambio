// Where the backend lives. Normally a fixed address (NEXT_PUBLIC_API_URL, default http://localhost:8080).
// The value "same-origin" is for a shared link (step 2.8): the page and the game server are reached through
// one public address, so requests are relative and the socket uses the address of the page itself.

const DEFAULT_URL = "http://localhost:8080";

const configured = () => process.env.NEXT_PUBLIC_API_URL ?? DEFAULT_URL;

/** Start of every REST address: empty when the page and the server share one address. */
export const apiBase = (): string => (configured() === "same-origin" ? "" : configured());

/** The WebSocket address (wss when the page is https). */
export function socketUrl(): string {
  if (configured() === "same-origin") {
    const scheme = window.location.protocol === "https:" ? "wss" : "ws";
    return `${scheme}://${window.location.host}/ws`;
  }
  return `${configured().replace(/^http/, "ws")}/ws`;
}
