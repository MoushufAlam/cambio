package com.cambio.game.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.cambio.common.exception.CambioException;
import com.cambio.common.exception.GameAlreadyStartedException;
import com.cambio.common.exception.NoGameException;
import com.cambio.common.exception.NotEnoughPlayersException;
import com.cambio.common.exception.RateLimitedException;
import com.cambio.common.exception.RoomNotFoundException;
import com.cambio.common.exception.ValidationFailedException;
import com.cambio.common.ratelimit.FixedWindowRateLimiter;
import com.cambio.game.dto.ActionLogEntry;
import com.cambio.game.dto.CommandRequest;
import com.cambio.game.dto.EventView;
import com.cambio.game.dto.GameEventsMessage;
import com.cambio.game.dto.GameViewMessage;
import com.cambio.game.engine.EventProjector;
import com.cambio.game.engine.Game;
import com.cambio.game.engine.GameEngine;
import com.cambio.game.engine.GameEvent;
import com.cambio.game.engine.GameEvent.RoundStarted;
import com.cambio.game.engine.GameEvent.SeatsShuffled;
import com.cambio.game.engine.Seating;
import com.cambio.game.engine.GameEvent.WrongStackRevealed;
import com.cambio.game.engine.IllegalCommandException;
import com.cambio.game.engine.Phase;
import com.cambio.game.engine.PlayerState;
import com.cambio.game.engine.Reveal;
import com.cambio.game.engine.RevealFactory;
import com.cambio.game.engine.ViewProjector;
import com.cambio.game.model.GameSession;
import com.cambio.room.dto.RoomEvent;
import com.cambio.room.model.Room;
import com.cambio.room.model.RoomPlayer;
import com.cambio.room.model.RoomState;
import com.cambio.room.service.RoomChanged;
import com.cambio.room.service.RoomService;

/**
 * Runs games: takes commands and timer calls, lets the engine decide, then tells everyone. Everything
 * happens while holding the room's lock, so two commands, or a command and a timer, never overlap.
 */
@Service
public class GameService {

	private static final Logger log = LoggerFactory.getLogger(GameService.class);
	private static final String TIMER = "timer";
	private static final Duration LIMIT_WINDOW = Duration.ofSeconds(5);
	/** R-ROOM-04: a player who stays away this long after the grace time is removed from the game. */
	private static final Duration ABSENT_REMOVAL = Duration.ofMinutes(10);
	/** R-ROOM-04: what one press of "give more time" adds. */
	private static final Duration EXTRA_TIME = Duration.ofSeconds(60);

	private final RoomService rooms;
	private final GameFactory games;
	private final GameTimer timer;
	private final ActionLog actionLog;
	private final ApplicationEventPublisher publisher;
	private final Clock clock;
	private final ViewProjector views;
	private final EventProjector eventViews = new EventProjector();
	private final RevealFactory reveals = new RevealFactory();
	private final FixedWindowRateLimiter limiter;

	public GameService(RoomService rooms, GameFactory games, GameTimer timer, ActionLog actionLog, ApplicationEventPublisher publisher,
			Clock clock, @Value("${cambio.rate-limit.commands-per-5-seconds:40}") int commandsPerWindow) {
		this.rooms = rooms;
		this.games = games;
		this.timer = timer;
		this.actionLog = actionLog;
		this.publisher = publisher;
		this.clock = clock;
		this.views = new ViewProjector(clock);
		this.limiter = new FixedWindowRateLimiter(clock, commandsPerWindow, LIMIT_WINDOW);
	}

	// ---------- commands ----------

	/** Carries out one command, or throws {@link CommandRejectedException} with nothing changed. A repeated commandId does nothing. */
	public void handle(String code, String playerId, CommandRequest request) {
		try {
			if (!limiter.tryAcquire(code + ":" + playerId)) {
				throw new RateLimitedException();   // R-SEC-07
			}
			rooms.withRoom(code, room -> {
				RoomPlayer player = rooms.requirePlayer(room, playerId);
				if (player.isNewCommand(request.commandId())) {
					run(room, playerId, request);
				}
				return null;
			});
		} catch (IllegalCommandException refused) {
			throw new CommandRejectedException(request.commandId(), refused.reason().name());
		} catch (CambioException refused) {
			throw new CommandRejectedException(request.commandId(), refused.code().name());
		}
	}

	private void run(Room room, String playerId, CommandRequest request) {
		Integer slot = request.payload() == null ? null : request.payload().slot();
		String action = request.type().name();
		try {
			switch (request.type()) {
				case START_GAME -> publish(room, playerId, action, null, startGame(room, playerId));
				case SCREEN_LEFT -> hideReveals(room, playerId);
				// The game hears about it through onRoomChanged, exactly as when a player leaves by themselves.
				case HOST_REMOVE -> rooms.removePlayer(room, otherPlayer(room, playerId, request));
				default -> publish(room, playerId, action, slot, play(room, playerId, request));
			}
		} catch (IllegalCommandException refused) {
			actionLog.record(room.code(), room.game(), playerId, action, slot, refused.reason().name(), List.of());
			throw refused;
		}
	}

	private List<GameEvent> play(Room room, String playerId, CommandRequest request) {
		GameSession session = requireGame(room);
		GameEngine engine = session.engine();
		Game game = session.game();
		return switch (request.type()) {
			case NEXT_ROUND -> {
				rooms.requireHost(room, playerId);
				yield engine.startNextRound(game, room.settings());
			}
			case HOST_TIMEOUT -> engine.putAway(game, otherPlayer(room, playerId, request));
			case STEP_AWAY -> engine.putAway(game, playerId);
			case HOST_GIVE_TIME -> giveTime(room, playerId, request);
			case I_AM_BACK -> engine.playerReturned(game, playerId);
			default -> engine.apply(game, CommandMapper.toEngine(playerId, request, game.pendingPower()));
		};
	}

	private List<GameEvent> startGame(Room room, String playerId) {
		rooms.requireHost(room, playerId);
		if (room.state() != RoomState.LOBBY) {
			throw new GameAlreadyStartedException();
		}
		if (room.players().size() < 2) {
			throw new NotEnoughPlayersException();
		}
		GameSession session = games.create(room.code(), room.players(), room.settings());
		room.setGame(session);
		// Somebody who is not connected when the game starts gets the same time to come back.
		for (RoomPlayer seated : room.players()) {
			if (!seated.isConnected()) {
				startGrace(room, session, seated.playerId());
			}
		}
		List<GameEvent> events = new ArrayList<>();
		if (room.settings().seating() != Seating.JOIN_ORDER) {
			events.add(new SeatsShuffled(session.game().players().stream().map(PlayerState::playerId).toList()));
		}
		events.add(new RoundStarted(session.game().roundNumber(), session.game().currentPlayer().playerId()));
		return events;
	}

	private static GameSession requireGame(Room room) {
		if (room.game() == null) {
			throw new NoGameException();
		}
		return room.game();
	}

	// R-ROOM-09: only the host, and only somebody else.
	private String otherPlayer(Room room, String hostId, CommandRequest request) {
		rooms.requireHost(room, hostId);
		String target = request.payload() == null ? null : request.payload().targetPlayerId();
		if (target == null || target.equals(hostId)) {
			throw new ValidationFailedException("payload.targetPlayerId must be another player");
		}
		return rooms.requirePlayer(room, target).playerId();
	}

	/** R-PEEK-04: the player's open reveals end at once and the table is told. Without an open reveal nothing happens. */
	private void hideReveals(Room room, String playerId) {
		GameSession session = requireGame(room);
		Instant now = clock.instant();
		boolean wasLooking = session.reveals().stream().anyMatch(r -> playerId.equals(r.viewerId()) && r.expiresAt().isAfter(now));
		if (wasLooking) {
			session.setReveals(session.reveals().stream().filter(r -> !playerId.equals(r.viewerId())).toList());
			send(room, playerId, "SCREEN_LEFT", null, "OK", List.of(new EventView("SCREEN_LEFT", Map.of("playerId", playerId))));
		}
	}

	/** R-ROOM-08: when a player leaves the room, the game goes on without them. Runs inside the room's lock. */
	@EventListener
	void onRoomChanged(RoomChanged change) {
		RoomEvent.Type type = change.event().type();
		if (type != RoomEvent.Type.PLAYER_LEFT && type != RoomEvent.Type.PLAYER_DISCONNECTED
				&& type != RoomEvent.Type.PLAYER_CONNECTED) {
			return;
		}
		rooms.withRoom(change.code(), room -> {
			GameSession session = room.game();
			String playerId = change.event().playerId();
			if (session == null || session.game().phase() == Phase.GAME_OVER || !isActiveSeat(session, playerId)) {
				return null;
			}
			if (session.manualTimers() && type != RoomEvent.Type.PLAYER_LEFT) {
				return null;
			}
			switch (type) {
				case PLAYER_LEFT -> {
					session.cancelGrace(playerId);
					session.cancelRemoval(playerId);
					publish(room, playerId, "LEAVE", null, session.engine().playerLeft(session.game(), playerId));
				}
				case PLAYER_DISCONNECTED -> playerDisconnected(room, session, playerId);
				default -> playerConnected(room, session, playerId);
			}
			return null;
		});
	}

	// ---------- a player's connection drops (R-ROOM-04) ----------

	private static boolean isActiveSeat(GameSession session, String playerId) {
		return session.game().players().stream().anyMatch(p -> p.playerId().equals(playerId) && !p.hasLeft());
	}

	private static boolean isAway(GameSession session, String playerId) {
		return session.game().players().stream().anyMatch(p -> p.playerId().equals(playerId) && p.isAway());
	}

	/** True while the game is waiting for this player to do something (take a card, place it, use a power). */
	private static boolean isWaitingOn(GameSession session, String playerId) {
		Phase phase = session.game().phase();
		boolean playerWait = phase == Phase.TURN_START || phase == Phase.AWAITING_PLACEMENT || phase == Phase.AWAITING_POWER;
		return playerWait && session.game().currentPlayer().playerId().equals(playerId);
	}

	private void startGrace(Room room, GameSession session, String playerId) {
		startGrace(room, session, playerId, clock.instant().plusSeconds(session.game().settings().reconnectSeconds()));
	}

	private void startGrace(Room room, GameSession session, String playerId, Instant ends) {
		String code = room.code();
		Duration length = Duration.between(clock.instant(), ends);
		session.startGrace(playerId, ends, timer.after(length, () -> graceOver(code, session, playerId, ends)));
	}

	/** Everyone sees a countdown. If it is their turn the table waits for them, not for the turn timer, so a dropped connection costs no penalty card. */
	private void playerDisconnected(Room room, GameSession session, String playerId) {
		startGrace(room, session, playerId);
		if (isWaitingOn(session, playerId)) {
			session.setTimer(session.game().waitId(), null, () -> { });
		}
		publish(room, playerId, "DISCONNECTED", null, List.of());
	}

	/** Coming back in time (or later, while still away) puts the player straight back in the game. */
	private void playerConnected(Room room, GameSession session, String playerId) {
		session.cancelGrace(playerId);
		session.cancelRemoval(playerId);
		List<GameEvent> events = new ArrayList<>();
		if (isAway(session, playerId)) {
			events.addAll(session.engine().playerReturned(session.game(), playerId));
		}
		if (isWaitingOn(session, playerId)) {
			session.setTimer(null, null, () -> { });   // the turn timer starts afresh
		}
		publish(room, playerId, "RECONNECTED", null, events);
	}

	/** The wait is over: the player is away (no penalty), and is removed if they stay away for 10 minutes. */
	private void graceOver(String code, GameSession session, String playerId, Instant ends) {
		try {
			rooms.withRoom(code, room -> {
				boolean current = room.game() == session && ends.equals(session.graceEnds().get(playerId));
				if (!current || session.game().phase() == Phase.GAME_OVER || !isActiveSeat(session, playerId)) {
					return null;
				}
				session.cancelGrace(playerId);
				session.startRemoval(playerId, timer.after(ABSENT_REMOVAL, () -> removeAfterAbsence(code, session, playerId)));
				publish(room, TIMER, "ABSENT_AWAY", null, session.engine().putAway(session.game(), playerId));
				return null;
			});
		} catch (RoomNotFoundException gone) {
			log.debug("Grace timer for removed room {}", code);
		} catch (RuntimeException unexpected) {
			log.error("Grace timer failed in room {}", code, unexpected);
		}
	}

	private void removeAfterAbsence(String code, GameSession session, String playerId) {
		try {
			rooms.withRoom(code, room -> {
				RoomPlayer player = room.players().stream().filter(p -> p.playerId().equals(playerId)).findFirst().orElse(null);
				if (room.game() == session && player != null && !player.isConnected() && isActiveSeat(session, playerId)) {
					rooms.removePlayer(room, playerId);
				}
				return null;
			});
		} catch (RoomNotFoundException gone) {
			log.debug("Removal timer for removed room {}", code);
		} catch (RuntimeException unexpected) {
			log.error("Removal timer failed in room {}", code, unexpected);
		}
	}

	/** R-ROOM-04: the host gives a disconnected player another minute. */
	private List<GameEvent> giveTime(Room room, String hostId, CommandRequest request) {
		String target = otherPlayer(room, hostId, request);
		GameSession session = requireGame(room);
		Instant ends = session.graceEnds().get(target);
		if (ends == null) {
			throw new ValidationFailedException("that player is not waiting to reconnect");
		}
		Instant from = ends.isAfter(clock.instant()) ? ends : clock.instant();
		startGrace(room, session, target, from.plus(EXTRA_TIME));
		return List.of();
	}

	// ---------- dev sandbox (only reachable through DevSandboxController, which exists under dev and test) ----------

	/** Puts a prepared game into the room, past its peek, with every timer off. */
	void installSandbox(String code, GameSession session) {
		rooms.withRoom(code, room -> {
			session.useManualTimers();
			room.setGame(session);
			publish(room, TIMER, "SANDBOX_START", null, session.engine().endPeek(session.game()));
			return null;
		});
	}

	/** Does what the timer would do now: ends the power, or closes the stack window. */
	void sandboxTimeUp(String code) {
		rooms.withRoom(code, room -> {
			GameSession session = requireSandbox(room);
			publish(room, TIMER, "SANDBOX_TIME_UP", null, expire(session));
			return null;
		});
	}

	<T> T withSandboxGame(String code, java.util.function.Function<Game, T> action) {
		return rooms.withRoom(code, room -> action.apply(requireSandbox(room).game()));
	}

	private static GameSession requireSandbox(Room room) {
		GameSession session = requireGame(room);
		if (!session.manualTimers()) {
			throw new ValidationFailedException("this room is not a sandbox");
		}
		return session;
	}

	// ---------- reading ----------

	/** The player's current picture, for a browser that just connected. Empty if they are not in a game. */
	public Optional<GameViewMessage> currentView(String code, String playerId) {
		return rooms.withRoom(code, room -> {
			rooms.requirePlayer(room, playerId);
			return isSeated(room, playerId) ? Optional.of(viewFor(room, playerId, List.of())) : Optional.empty();
		});
	}

	/** For the dev endpoint. */
	public List<ActionLogEntry> actionLog(String code) {
		return rooms.withRoom(code, room -> room.game() == null ? List.of() : room.game().actionLog());
	}

	// ---------- timers ----------

	/** Keeps exactly one timer running, for whatever the game is waiting on now. The same wait keeps its timer. */
	private void syncTimer(Room room) {
		GameSession session = room.game();
		String waitId = session.game().waitId();
		if (waitId != null && waitId.equals(session.timedWaitId())) {
			return;
		}
		if (isWaitingOn(session, session.game().currentPlayer().playerId())
				&& session.graceEnds().containsKey(session.game().currentPlayer().playerId())) {
			// The table is waiting for a player who dropped: their grace countdown replaces the turn timer.
			session.setTimer(waitId, null, () -> { });
			return;
		}
		int seconds = session.manualTimers() ? 0 : secondsFor(session.game());
		if (seconds == 0) {
			session.setTimer(waitId, null, () -> { });
			return;
		}
		Duration length = Duration.ofSeconds(seconds);
		String code = room.code();
		session.setTimer(waitId, clock.instant().plus(length), timer.after(length, () -> timeUp(code, session, waitId)));
	}

	// R-PEEK-02, R-TURN-09 (0 = off), R-POWER-05, R-STACK-07, R-STACK-08 (the look after a Jack).
	private static int secondsFor(Game game) {
		return switch (game.phase()) {
			case PEEK -> game.settings().peekSeconds();
			case TURN_START, AWAITING_PLACEMENT -> game.settings().turnSeconds();
			case AWAITING_POWER -> game.settings().powerSeconds();
			case STACK_WINDOW -> game.stackWindow().stackable() ? game.settings().stackSeconds() : game.settings().lookSeconds();
			case ROUND_OVER, GAME_OVER -> 0;
		};
	}

	/** A timer fired. If the game has moved on since it was set, it does nothing. */
	private void timeUp(String code, GameSession session, String waitId) {
		try {
			rooms.withRoom(code, room -> {
				String actor = session.game().currentPlayer().playerId();
				boolean actorIsDropped = isWaitingOn(session, actor) && session.graceEnds().containsKey(actor);
				// A dropped player's countdown replaces the turn timer, even if a cancel arrived a moment late.
				if (room.game() == session && waitId.equals(session.game().waitId()) && !actorIsDropped) {
					String action = session.game().phase() + "_TIME_UP";
					publish(room, TIMER, action, null, expire(session));
				}
				return null;
			});
		} catch (RoomNotFoundException gone) {
			log.debug("Timer for removed room {}", code);
		} catch (RuntimeException unexpected) {
			log.error("Timer failed in room {}", code, unexpected);
		}
	}

	private static List<GameEvent> expire(GameSession session) {
		GameEngine engine = session.engine();
		Game game = session.game();
		return switch (game.phase()) {
			case PEEK -> engine.endPeek(game);
			case TURN_START, AWAITING_PLACEMENT -> engine.expireTurn(game);
			case AWAITING_POWER -> engine.expirePower(game);
			case STACK_WINDOW -> engine.closeStackWindow(game, game.stackWindow().id());
			case ROUND_OVER, GAME_OVER -> List.of();
		};
	}

	// ---------- telling everyone ----------

	private void publish(Room room, String actor, String action, Integer slot, List<GameEvent> events) {
		GameSession session = room.game();
		updateReveals(session, events);
		syncTimer(room);
		rooms.changeState(room, stateFor(session.game().phase()), session.game().currentPlayer().playerId());
		boolean wrongStack = events.stream().anyMatch(WrongStackRevealed.class::isInstance);
		send(room, actor, action, slot, wrongStack ? "WRONG" : "OK", eventViews.project(events, null));
	}

	private void updateReveals(GameSession session, List<GameEvent> events) {
		Instant now = clock.instant();
		List<Reveal> updated = new ArrayList<>(reveals.update(session.game(), session.reveals(), events, now));
		if (events.stream().anyMatch(RoundStarted.class::isInstance)) {
			for (PlayerState player : session.game().players()) {
				if (!player.hasLeft()) {
					updated.addAll(reveals.forPeek(session.game(), player.playerId(), now));
				}
			}
		}
		session.setReveals(updated);
	}

	/** After the last round the room is a lobby again, so new friends can join and the host can start over. */
	private static RoomState stateFor(Phase phase) {
		return switch (phase) {
			case ROUND_OVER -> RoomState.BETWEEN_ROUNDS;
			case GAME_OVER -> RoomState.LOBBY;
			default -> RoomState.PLAYING;
		};
	}

	private void send(Room room, String actor, String action, Integer slot, String result, List<EventView> publicEvents) {
		actionLog.record(room.code(), room.game(), actor, action, slot, result, publicEvents);
		room.nextVersion();
		Map<String, GameViewMessage> perPlayer = new LinkedHashMap<>();
		for (RoomPlayer player : room.players()) {
			if (isSeated(room, player.playerId())) {
				perPlayer.put(player.playerId(), viewFor(room, player.playerId(), publicEvents));
			}
		}
		publisher.publishEvent(new GameChanged(room.code(), new GameEventsMessage(room.version(), publicEvents), perPlayer));
	}

	private static boolean isSeated(Room room, String playerId) {
		return room.game() != null && room.game().names().containsKey(playerId);
	}

	private GameViewMessage viewFor(Room room, String playerId, List<EventView> publicEvents) {
		GameSession session = room.game();
		Long endsAt = session.waitEndsAt() == null ? null : session.waitEndsAt().toEpochMilli();
		Map<String, Long> absent = new LinkedHashMap<>();
		session.graceEnds().forEach((id, ends) -> absent.put(id, ends.toEpochMilli()));
		return new GameViewMessage(views.viewFor(session.game(), playerId, room.version(), session.reveals()), session.names(), endsAt,
				clock.instant().toEpochMilli(), absent, publicEvents);
	}
}
