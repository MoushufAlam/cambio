package com.cambio.room.model;

import java.util.HashSet;
import java.util.Set;

/**
 * A player in a room. Only a hash of the secret token is kept, so nothing in memory or in a log can
 * be used to act as this player (R-ROOM-03, R-SEC-03).
 */
public final class RoomPlayer {

	/** Open sockets of this player; two browser tabs are two entries. */
	private final Set<String> sessionIds = new HashSet<>();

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

	public Set<String> sessionIds() {
		return Set.copyOf(sessionIds);
	}

	public boolean isConnected() {
		return !sessionIds.isEmpty();
	}

	void addSession(String sessionId) {
		sessionIds.add(sessionId);
	}

	void removeSession(String sessionId) {
		sessionIds.remove(sessionId);
	}

	@Override
	public String toString() {
		return "RoomPlayer[" + playerId + "]";
	}
}
