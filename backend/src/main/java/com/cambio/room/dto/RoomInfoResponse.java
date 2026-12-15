package com.cambio.room.dto;

import java.util.List;

/** Public lobby information about a room. */
public record RoomInfoResponse(String code, String state, String hostId, int capacity, List<PlayerInfo> players, SettingsInfo settings) {
}
