import type { RoomInfo, SettingsInfo } from "@/types/api";

export const settings: SettingsInfo = {
  rounds: 3,
  minCircles: 1,
  peekSeconds: 8,
  stackSeconds: 5,
  powerSeconds: 12,
  turnSeconds: 60,
  wrongCambioPenalty: 20,
  correctCambioOthersBonus: 10,
  undealtPenaltyPoints: 50,
  seating: "RANDOM_START",
  reconnectSeconds: 60,
  viewSeconds: 10,
  lookSeconds: 5,
  flashSeconds: 3,
};

/** A room whose first player is the host. Names are listed in join order; p_0 is the host. */
export function room(
  names: string[],
  extra: Partial<RoomInfo> & { online?: number[] } = {},
): RoomInfo {
  const { online = [], ...rest } = extra;
  return {
    code: "ABCDE",
    version: 1,
    state: "LOBBY",
    locked: false,
    hostId: "p_0",
    capacity: 8,
    settings,
    players: names.map((name, i) => ({
      playerId: `p_${i}`,
      name,
      host: i === 0,
      connected: online.includes(i),
    })),
    ...rest,
  };
}

import type { GameViewMessage, PlayerView, SeatView } from "@/types/game";

/** A seat with slots 1..n face down; pass the numbers of emptied slots to make them dashed. */
export function seat(playerId: string, slots = 4, empty: number[] = []): SeatView {
  return {
    playerId,
    left: false,
    away: false,
    slots: Array.from({ length: slots }, (_, i) => ({
      slot: i + 1,
      state: empty.includes(i + 1) ? "EMPTY" : "FACE_DOWN",
    })),
  };
}

/** A two-player view (p_0 is me) in the given phase; override anything. */
export function playerView(extra: Partial<PlayerView> = {}): PlayerView {
  return {
    version: 1,
    viewerId: "p_0",
    phase: "TURN_START",
    round: 1,
    currentPlayerId: "p_0",
    drawPileSize: 36,
    discardSize: 1,
    discardTop: { rank: "THREE", suit: "HEARTS" },
    seats: [seat("p_0"), seat("p_1")],
    scores: [
      { playerId: "p_0", cumulativeScore: 0 },
      { playerId: "p_1", cumulativeScore: 0 },
    ],
    stackWindow: null,
    pendingPower: null,
    heldCard: null,
    reveals: [],
    lastRound: null,
    standings: null,
    allowedActions: ["STEP_AWAY"],
    ...extra,
  };
}

export function gameMessage(
  extra: Partial<PlayerView> = {},
  wait: number | null = null,
): GameViewMessage {
  return {
    view: playerView(extra),
    names: { p_0: "Asha", p_1: "Ravi" },
    waitEndsAtEpochMs: wait,
    serverTimeEpochMs: Date.now(),
    absentUntilEpochMs: {},
    events: [],
  };
}
