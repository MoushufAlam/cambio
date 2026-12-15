package com.cambio.room.dto;

import java.util.List;

/** Public lobby information about a room. The version grows with every change. */
public record RoomInfoResponse(String code, long version, String state, boolean locked, String hostId, int capacity, List<PlayerInfo> players, SettingsInfo settings) {
}
