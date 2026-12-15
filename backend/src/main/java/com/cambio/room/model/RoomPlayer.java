package com.cambio.room.model;

/**
 * A player in a room. Only a hash of the secret token is kept, so nothing in memory or in a log can
 * be used to act as this player (R-ROOM-03, R-SEC-03).
 */
public final class RoomPlayer {

	private final String playerId;
	private final String name;
	private final byte[] tokenHash;

	public RoomPlayer(String playerId, String name, byte[] tokenHash) {
		this.playerId = playerId;
		this.name = name;
		this.tokenHash = tokenHash.clone();
	}

	public String playerId() {
		return playerId;
	}

	public String name() {
		return name;
	}

	public byte[] tokenHash() {
		return tokenHash.clone();
	}

	@Override
	public String toString() {
		return "RoomPlayer[" + playerId + "]";
	}
}
