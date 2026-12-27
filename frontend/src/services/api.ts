import { apiBase } from "./endpoint";
import type { ApiProblem, RoomAccess, RoomInfo, SettingsRequest } from "@/types/api";

/** A refused request. The code is the backend's stable code, or NETWORK / UNKNOWN. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

async function request<T>(path: string, init: RequestInit & { token?: string } = {}): Promise<T> {
  const { token, ...rest } = init;
  const headers: Record<string, string> = {};
  if (rest.body) headers["Content-Type"] = "application/json";
  if (token) headers["X-Player-Token"] = token;
  let response: Response;
  try {
    response = await fetch(`${apiBase()}${path}`, { ...rest, headers });
  } catch {
    throw new ApiError(0, "NETWORK", "Cannot reach the server");
  }
  if (response.status === 204) return undefined as T;
  const body: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const problem = body as Partial<ApiProblem> | null;
    throw new ApiError(
      response.status,
      problem?.code ?? "UNKNOWN",
      problem?.detail ?? "Something went wrong",
    );
  }
  return body as T;
}

const json = (method: string, body: unknown): RequestInit => ({
  method,
  body: JSON.stringify(body),
});

export const api = {
  createRoom: (name: string, settings: SettingsRequest) =>
    request<RoomAccess>("/api/rooms", json("POST", { name, settings })),
  joinRoom: (code: string, name: string) =>
    request<RoomAccess>(`/api/rooms/${encodeURIComponent(code)}/join`, json("POST", { name })),
  getRoom: (code: string) => request<RoomInfo>(`/api/rooms/${encodeURIComponent(code)}`),
  leaveRoom: (code: string, token: string) =>
    request<void>(`/api/rooms/${encodeURIComponent(code)}/leave`, { method: "POST", token }),
  setLocked: (code: string, token: string, locked: boolean) =>
    request<RoomInfo>(`/api/rooms/${encodeURIComponent(code)}/lock`, {
      ...json("PUT", { locked }),
      token,
    }),
  makeHost: (code: string, token: string, playerId: string) =>
    request<RoomInfo>(`/api/rooms/${encodeURIComponent(code)}/host`, {
      ...json("PUT", { playerId }),
      token,
    }),
  updateSettings: (code: string, token: string, settings: SettingsRequest) =>
    request<RoomInfo>(`/api/rooms/${encodeURIComponent(code)}/settings`, {
      ...json("PUT", settings),
      token,
    }),
};
