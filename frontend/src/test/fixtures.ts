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
