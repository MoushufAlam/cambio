package com.cambio.room.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import com.cambio.game.engine.GameSettings;

/**
 * One party. Everything that changes a room runs while holding {@link #lock()}, so joins, leaves and
 * setting changes for the same room never overlap (CLAUDE.md, Concurrency). Players are kept in the
 * order they joined, which decides who becomes host if the host leaves (R-ROOM-05).
 */
public final class Room {

	/** R-SETUP-02: at most 8 players. */
	public static final int MAX_PLAYERS = 8;

	private final String code;
	private final Instant createdAt;
	private final ReentrantLock lock = new ReentrantLock();
	private final List<RoomPlayer> players = new ArrayList<>();
	private String hostId;
	private GameSettings settings;
	private RoomState state = RoomState.LOBBY;
	private Instant emptySince;
	private boolean closed;

	public Room(String code, Instant createdAt, GameSettings settings) {
		this.code = code;
		this.createdAt = createdAt;
		this.settings = settings;
	}

	public String code() {
		return code;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public ReentrantLock lock() {
		return lock;
	}

	public List<RoomPlayer> players() {
		return Collections.unmodifiableList(players);
	}

	public String hostId() {
		return hostId;
	}

	public GameSettings settings() {
		return settings;
	}

	public RoomState state() {
		return state;
	}

	/** When the last player left, or null while someone is in the room. */
	public Instant emptySince() {
		return emptySince;
	}

	public boolean isClosed() {
		return closed;
	}

	public boolean isFull() {
		return players.size() >= MAX_PLAYERS;
	}

	public void addPlayer(RoomPlayer player) {
		players.add(player);
		if (hostId == null) {
			hostId = player.playerId();
		}
		emptySince = null;
	}

	/** Removes a player. R-ROOM-05: if the host left, the player who joined earliest becomes host. */
	public void removePlayer(String playerId, Instant now) {
		players.removeIf(p -> p.playerId().equals(playerId));
		if (players.isEmpty()) {
			hostId = null;
			emptySince = now;
		} else if (playerId.equals(hostId)) {
			hostId = players.get(0).playerId();
		}
	}

	public void setSettings(GameSettings settings) {
		this.settings = settings;
	}

	public void setState(RoomState state) {
		this.state = state;
	}

	public void close() {
		this.closed = true;
	}
}
