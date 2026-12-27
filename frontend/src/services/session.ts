/** Remembers who you are in a room, so a reload or a lost connection can come back (R-ROOM-04). */

export interface Session {
  code: string;
  playerId: string;
  token: string;
}

const PREFIX = "cambio.session.";
const key = (code: string) => `${PREFIX}${code.toUpperCase()}`;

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

/** Every room this browser holds a seat in. */
export function listSessions(): Session[] {
  const found: Session[] = [];
  for (let i = 0; i < window.localStorage.length; i++) {
    const name = window.localStorage.key(i);
    if (name?.startsWith(PREFIX)) {
      const session = loadSession(name.slice(PREFIX.length));
      if (session) found.push(session);
    }
  }
  return found;
}

export function clearSession(code: string): void {
  window.localStorage.removeItem(key(code));
}
