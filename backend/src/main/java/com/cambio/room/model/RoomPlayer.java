package com.cambio.room.model;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A player in a room. Only a hash of the secret token is kept, so nothing in memory or in a log can
 * be used to act as this player (R-ROOM-03, R-SEC-03).
 */
public final class RoomPlayer {

	private static final int REMEMBERED_COMMANDS = 200;

	/** Open sockets of this player; two browser tabs are two entries. */
	private final Set<String> sessionIds = new HashSet<>();

	/** The last command ids, so a command sent twice is carried out once. */
	private final Set<String> recentCommandIds = new LinkedHashSet<>();

	/** Since when this player has had no open socket, or null while they have one. R-ROOM-05. */
	private Instant absentSince;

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

	public Instant absentSince() {
		return absentSince;
	}

	void markAbsent(Instant since) {
		this.absentSince = since;
	}

	/** Remembers the id; false if it was already used recently. */
	public boolean isNewCommand(String commandId) {
		if (!recentCommandIds.add(commandId)) {
			return false;
		}
		if (recentCommandIds.size() > REMEMBERED_COMMANDS) {
			recentCommandIds.remove(recentCommandIds.iterator().next());
		}
		return true;
	}

	void addSession(String sessionId) {
		sessionIds.add(sessionId);
		absentSince = null;
	}

	void removeSession(String sessionId) {
		sessionIds.remove(sessionId);
	}

	@Override
	public String toString() {
		return "RoomPlayer[" + playerId + "]";
	}
}
