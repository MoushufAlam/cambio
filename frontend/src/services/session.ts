/** Remembers who you are in a room, so a reload or a lost connection can come back (R-ROOM-04). */

export interface Session {
  code: string;
  playerId: string;
  token: string;
}

const key = (code: string) => `cambio.session.${code.toUpperCase()}`;

export function saveSession(session: Session): void {
  window.localStorage.setItem(key(session.code), JSON.stringify(session));
}

export function loadSession(code: string): Session | null {
  const raw = window.localStorage.getItem(key(code));
  if (!raw) return null;
  try {
    const value = JSON.parse(raw) as Partial<Session>;
    if (value.code && value.playerId && value.token) return value as Session;
  } catch {
    // fall through: a damaged entry counts as no session
  }
  return null;
}

export function clearSession(code: string): void {
  window.localStorage.removeItem(key(code));
}
