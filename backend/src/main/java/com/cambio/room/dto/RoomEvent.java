package com.cambio.room.dto;

/**
 * One lobby change, sent to everyone in the room. It carries the whole public lobby afterwards, so a
 * client that missed something is right again with the next event; older versions are ignored (D-021).
 *
 * @param playerId who it is about
 */
public record RoomEvent(Type type, String playerId, RoomInfoResponse room) {

	public enum Type {
		PLAYER_JOINED, PLAYER_LEFT, HOST_CHANGED, SETTINGS_CHANGED, PLAYER_CONNECTED, PLAYER_DISCONNECTED,
		/** The room moved between lobby, playing and between rounds. */
		STATE_CHANGED,
		/** The host locked or unlocked the room. */
		LOCK_CHANGED
	}
}
