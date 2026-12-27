package com.cambio.room.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import com.cambio.game.engine.GameSettings;
import com.cambio.game.model.GameSession;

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
	private Instant unattendedSince;
	private long version;
	private GameSession game;
	private boolean closed;
	private boolean locked;

	public Room(String code, Instant createdAt, GameSettings settings) {
		this.code = code;
		this.createdAt = createdAt;
		this.settings = settings;
		this.unattendedSince = createdAt;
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

	/** R-ROOM-06: since when nobody has been connected, or null while someone is. A new player restarts the wait. */
	public Instant unattendedSince() {
		return unattendedSince;
	}

	/** Grows with every announced change, so clients can ignore older news (D-021). */
	public long version() {
		return version;
	}

	public void nextVersion() {
		version++;
	}

	public boolean isClosed() {
		return closed;
	}

	/** R-ROOM-10: while locked, nobody new can join. */
	public boolean isLocked() {
		return locked;
	}

	public void setLocked(boolean locked) {
		this.locked = locked;
	}

	/** R-ROOM-11: the given player, who must be in the room, becomes host. */
	public void setHost(String playerId) {
		this.hostId = playerId;
	}

	public boolean isFull() {
		return players.size() >= MAX_PLAYERS;
	}

	public void addPlayer(RoomPlayer player, Instant now) {
		player.markAbsent(now);   // not connected yet: the wait for a first socket counts too
		players.add(player);
		if (hostId == null) {
			hostId = player.playerId();
		}
		if (unattendedSince != null) {
			unattendedSince = now;
		}
	}

	/** True if the player was not connected before this socket. */
	public boolean connect(RoomPlayer player, String sessionId) {
		boolean first = !player.isConnected();
		player.addSession(sessionId);
		unattendedSince = null;
		return first;
	}

	/** True if this was the player's last open socket. Calling it twice for one socket is harmless. */
	public boolean disconnect(RoomPlayer player, String sessionId, Instant now) {
		boolean was = player.isConnected();
		player.removeSession(sessionId);
		if (!player.isConnected() && was) {
			player.markAbsent(now);
		}
		startWaitIfUnattended(now);
		return was && !player.isConnected();
	}

	private void startWaitIfUnattended(Instant now) {
		if (unattendedSince == null && players.stream().noneMatch(RoomPlayer::isConnected)) {
			unattendedSince = now;
		}
	}

	/**
	 * R-ROOM-05: a host who has had no open socket for longer than {@code grace} hands the room to the player
	 * who joined earliest among those connected. False if nothing changed (host present, in time, or nobody to hand to).
	 */
	public boolean handOverAbsentHost(Instant now, Duration grace) {
		RoomPlayer host = players.stream().filter(p -> p.playerId().equals(hostId)).findFirst().orElse(null);
		if (host == null || host.isConnected() || host.absentSince() == null || now.isBefore(host.absentSince().plus(grace))) {
			return false;
		}
		RoomPlayer next = players.stream().filter(p -> p != host && p.isConnected()).findFirst().orElse(null);
		if (next == null) {
			return false;
		}
		hostId = next.playerId();
		return true;
	}

	/** Removes a player. R-ROOM-05: if the host left, the player who joined earliest becomes host. */
	public void removePlayer(String playerId, Instant now) {
		players.removeIf(p -> p.playerId().equals(playerId));
		if (players.isEmpty()) {
			hostId = null;
		} else if (playerId.equals(hostId)) {
			hostId = players.get(0).playerId();
		}
		startWaitIfUnattended(now);
	}

	public void setSettings(GameSettings settings) {
		this.settings = settings;
	}

	public void setState(RoomState state) {
		this.state = state;
	}

	/** The running or last finished game, or null before the first one. */
	public GameSession game() {
		return game;
	}

	public void setGame(GameSession game) {
		this.game = game;
	}

	public void close() {
		this.closed = true;
	}
}
