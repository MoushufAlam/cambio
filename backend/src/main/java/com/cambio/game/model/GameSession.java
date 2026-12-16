package com.cambio.game.model;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.cambio.game.dto.ActionLogEntry;
import com.cambio.game.engine.Game;
import com.cambio.game.engine.GameEngine;
import com.cambio.game.engine.Reveal;

/** A running game in a room: the engine, its state, who may still see which card, and the action log. Guarded by the room's lock. */
public final class GameSession {

	private static final int LOG_LIMIT = 2000;

	private final GameEngine engine;
	private final Game game;
	private final Map<String, String> names;
	private final Deque<ActionLogEntry> actionLog = new ArrayDeque<>();
	private List<Reveal> reveals = List.of();
	private String timedWaitId;
	private Instant waitEndsAt;
	private Runnable cancelTimer = () -> { };
	private long lastSeq;
	private boolean manualTimers;
	private final Map<String, Instant> graceEnds = new HashMap<>();
	private final Map<String, Runnable> graceTimers = new HashMap<>();
	private final Map<String, Runnable> removalTimers = new HashMap<>();

	public GameSession(GameEngine engine, Game game, Map<String, String> names) {
		this.engine = engine;
		this.game = game;
		this.names = Map.copyOf(names);
	}

	/** Dev sandbox: nothing expires by itself and nobody is put away for disconnecting. */
	public boolean manualTimers() {
		return manualTimers;
	}

	public void useManualTimers() {
		this.manualTimers = true;
	}

	public GameEngine engine() {
		return engine;
	}

	public Game game() {
		return game;
	}

	/** Seat names by player id, kept even after a player leaves. */
	public Map<String, String> names() {
		return names;
	}

	public List<Reveal> reveals() {
		return reveals;
	}

	public void setReveals(List<Reveal> reveals) {
		this.reveals = List.copyOf(reveals);
	}

	/** The wait the current timer belongs to, or null. */
	public String timedWaitId() {
		return timedWaitId;
	}

	public Instant waitEndsAt() {
		return waitEndsAt;
	}

	/** Replaces the running timer; the old one is cancelled. */
	public void setTimer(String waitId, Instant endsAt, Runnable cancel) {
		cancelTimer.run();
		this.timedWaitId = waitId;
		this.waitEndsAt = endsAt;
		this.cancelTimer = cancel;
	}

	/** Players whose connection dropped, and when the table stops waiting for them (R-ROOM-04). */
	public Map<String, Instant> graceEnds() {
		return Map.copyOf(graceEnds);
	}

	/** Starts, or restarts, the wait for a player to come back. */
	public void startGrace(String playerId, Instant ends, Runnable cancelTimer) {
		cancelGrace(playerId);
		graceEnds.put(playerId, ends);
		graceTimers.put(playerId, cancelTimer);
	}

	public void cancelGrace(String playerId) {
		Runnable cancel = graceTimers.remove(playerId);
		graceEnds.remove(playerId);
		if (cancel != null) {
			cancel.run();
		}
	}

	/** After the grace time the player is away; this timer removes them if they never come back. */
	public void startRemoval(String playerId, Runnable cancelTimer) {
		cancelRemoval(playerId);
		removalTimers.put(playerId, cancelTimer);
	}

	public void cancelRemoval(String playerId) {
		Runnable cancel = removalTimers.remove(playerId);
		if (cancel != null) {
			cancel.run();
		}
	}

	public long nextSeq() {
		return ++lastSeq;
	}

	public void addToLog(ActionLogEntry entry) {
		if (actionLog.size() == LOG_LIMIT) {
			actionLog.removeFirst();
		}
		actionLog.addLast(entry);
	}

	public List<ActionLogEntry> actionLog() {
		return List.copyOf(actionLog);
	}
}
