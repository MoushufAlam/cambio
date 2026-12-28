// The dev sandbox's REST calls. The backend serves these only under its dev and test profiles.

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export interface SandboxSeat {
  name: string;
  playerId: string;
  token: string;
}

/** Every hand, face up: the sandbox only. */
export type SandboxHands = Record<string, { slot: number; card: { rank: string; suit: string } }[]>;

export interface SandboxRoom {
  code: string;
  players: SandboxSeat[];
}

async function post(path: string, body?: unknown): Promise<Response> {
  let response: Response;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method: "POST",
      headers: body ? { "Content-Type": "application/json" } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error("Cannot reach the server. Is the backend running with the dev profile?");
  }
  if (!response.ok) {
    const problem = (await response.json().catch(() => null)) as { detail?: string } | null;
    throw new Error(problem?.detail ?? `The server refused this (${response.status})`);
  }
  return response;
}

export const sandboxApi = {
  create: async (hands: (string | null)[][], discardTop: string | null, drawPile?: string[]) =>
    (await (await post("/dev/sandbox", { hands, discardTop, drawPile })).json()) as SandboxRoom,
  cards: async (code: string): Promise<SandboxHands> => {
    const response = await fetch(`${BASE_URL}/dev/sandbox/${encodeURIComponent(code)}/cards`);
    if (!response.ok) throw new Error(`The server refused this (${response.status})`);
    return ((await response.json()) as { hands: SandboxHands }).hands;
  },
  timeUp: async (code: string) => {
    await post(`/dev/sandbox/${encodeURIComponent(code)}/time-up`);
  },
  nextCard: async (code: string, rank: string) => {
    await post(`/dev/sandbox/${encodeURIComponent(code)}/next-card?rank=${rank}`);
  },
};
