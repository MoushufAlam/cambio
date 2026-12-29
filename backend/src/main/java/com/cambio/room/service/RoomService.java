package com.cambio.room.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.cambio.common.exception.GameAlreadyStartedException;
import com.cambio.common.exception.InvalidSettingsException;
import com.cambio.common.exception.InvalidTokenException;
import com.cambio.common.exception.NameTakenException;
import com.cambio.common.exception.NotHostException;
import com.cambio.common.exception.RoomFullException;
import com.cambio.common.exception.RoomLockedException;
import com.cambio.common.exception.ValidationFailedException;
import com.cambio.common.exception.RoomNotFoundException;
import com.cambio.common.exception.SettingsLockedException;
import com.cambio.game.engine.GameSettings;
import com.cambio.game.engine.InvalidGameSetupException;
import com.cambio.game.engine.Seating;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.RoomEvent;
import com.cambio.room.dto.RoomInfoResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.model.Room;
import com.cambio.room.model.RoomPlayer;
import com.cambio.room.model.RoomState;
import com.cambio.room.repository.RoomRepository;

/**
 * All decisions about rooms. Every change to a room happens while holding that room's lock, so
 * capacity, names and host changes cannot race (CLAUDE.md, Concurrency). Tokens are never logged.
 */
@Service
public class RoomService {

	/** R-ROOM-06: a room with nobody connected is removed after this long. */
	static final Duration UNATTENDED_LIFETIME = Duration.ofMinutes(10);
	private static final int MAX_NAME_LENGTH = 20;
	private static final int CODE_ATTEMPTS = 50;
	private static final Logger log = LoggerFactory.getLogger(RoomService.class);

	private final RoomRepository rooms;
	private final RoomCodeGenerator codes;
	private final PlayerTokenService tokens;
	private final Clock clock;
	private final SecureRandom random;
	private final ApplicationEventPublisher events;

	public RoomService(RoomRepository rooms, RoomCodeGenerator codes, PlayerTokenService tokens, Clock clock, SecureRandom random,
			ApplicationEventPublisher events) {
		this.rooms = rooms;
		this.codes = codes;
		this.tokens = tokens;
		this.clock = clock;
		this.random = random;
		this.events = events;
	}

	/** R-ROOM-01: a host creates a party with their rules and gets a room code. */
	public RoomAccessResponse createRoom(CreateRoomRequest request) {
		SettingsRequest requested = request.settings();
		if (requested.rounds() == null) {
			throw new ValidationFailedException("settings.rounds is required");
		}
		GameSettings settings = mergeSettings(GameSettings.defaults(requested.rounds()).withSeating(Seating.RANDOM_START), requested);
		String name = cleanName(request.name());
		String token = tokens.newToken();
		RoomPlayer host = new RoomPlayer(newPlayerId(null), name, tokens.hash(token));
		for (int attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
			Room room = new Room(codes.next(), clock.instant(), settings);
			room.addPlayer(host, clock.instant());
			// R-ROOM-02: a code is only used if nobody else has it.
			if (rooms.saveIfAbsent(room)) {
				log.info("ROOM_CREATED room={} host={}", room.code(), host.playerId());
				return new RoomAccessResponse(room.code(), host.playerId(), token);
			}
		}
		throw new IllegalStateException("No free room code found");
	}

	/** R-ROOM-03, R-ROOM-04, R-SETUP-02: join with a name; refused when full or once the game has started. */
	public RoomAccessResponse joinRoom(String code, JoinRoomRequest request) {
		String name = cleanName(request.name());
		return withRoom(code, room -> {
			if (room.state() != RoomState.LOBBY) {
				throw new GameAlreadyStartedException();
			}
			if (room.isLocked()) {
				throw new RoomLockedException();
			}
			if (room.isFull()) {
				throw new RoomFullException();
			}
			if (room.players().stream().anyMatch(p -> sameName(p.name(), name))) {
				throw new NameTakenException();
			}
			String token = tokens.newToken();
			RoomPlayer player = new RoomPlayer(newPlayerId(room), name, tokens.hash(token));
			room.addPlayer(player, clock.instant());
			announce(room, RoomEvent.Type.PLAYER_JOINED, player.playerId());
			log.info("PLAYER_JOINED room={} player={} players={}", room.code(), player.playerId(), room.players().size());
			return new RoomAccessResponse(room.code(), player.playerId(), token);
		});
	}

	/** Public lobby information. Contains no token. */
	public RoomInfoResponse getRoom(String code) {
		return withRoom(code, RoomMapper::info);
	}

	/** A player leaves the room for good. */
	public void leaveRoom(String code, String token) {
		withRoom(code, room -> {
			removePlayer(room, authenticate(room, token).playerId());
			return null;
		});
	}

	/**
	 * Takes a player out of the room; the caller holds the room's lock. R-ROOM-05: if the host left, the
	 * player who joined earliest becomes host. A running game hears about it through the announcement.
	 */
	public void removePlayer(Room room, String playerId) {
		RoomPlayer player = requirePlayer(room, playerId);
		String hostBefore = room.hostId();
		room.removePlayer(playerId, clock.instant());
		announce(room, RoomEvent.Type.PLAYER_LEFT, playerId, player.sessionIds());
		if (room.hostId() != null && !room.hostId().equals(hostBefore)) {
			announce(room, RoomEvent.Type.HOST_CHANGED, room.hostId());
		}
		log.info("PLAYER_LEFT room={} player={} players={} host={}", room.code(), playerId, room.players().size(), room.hostId());
	}

	/** Moves the room to a new state and tells everyone, if it is a change; the caller holds the room's lock. */
	public void changeState(Room room, RoomState state, String playerId) {
		if (room.state() != state) {
			room.setState(state);
			announce(room, RoomEvent.Type.STATE_CHANGED, playerId);
		}
	}

	public RoomPlayer requirePlayer(Room room, String playerId) {
		return room.players().stream().filter(p -> p.playerId().equals(playerId)).findFirst().orElseThrow(InvalidTokenException::new);
	}

	/** R-ROOM-09. */
	public void requireHost(Room room, String playerId) {
		if (!playerId.equals(room.hostId())) {
			throw new NotHostException();
		}
	}

	/** R-ROOM-09: only the host, and only before the game or between rounds. */
	public RoomInfoResponse updateSettings(String code, String token, SettingsRequest request) {
		return withRoom(code, room -> {
			RoomPlayer player = authenticate(room, token);
			requireHost(room, player.playerId());
			if (room.state() == RoomState.PLAYING) {
				throw new SettingsLockedException();
			}
			room.setSettings(mergeSettings(room.settings(), request));
			announce(room, RoomEvent.Type.SETTINGS_CHANGED, player.playerId());
			log.info("SETTINGS_CHANGED room={} by={}", room.code(), player.playerId());
			return RoomMapper.info(room);
		});
	}

	/**
	 * A socket proves who it is (R-SEC-03) and is counted at once, under the lock, so a player who is
	 * leaving cannot slip in. The same token works again after a disconnect (R-ROOM-04). Returns the player id.
	 */
	public String connect(String code, String token, String sessionId) {
		return withRoom(code, room -> {
			RoomPlayer player = authenticate(room, token);
			if (room.connect(player, sessionId)) {
				announce(room, RoomEvent.Type.PLAYER_CONNECTED, player.playerId());
				log.info("PLAYER_CONNECTED room={} player={}", room.code(), player.playerId());
			}
			return player.playerId();
		});
	}

	/** A socket closed. The player keeps their seat (R-ROOM-04). Nothing happens if they or the room are gone. */
	public void disconnect(String code, String playerId, String sessionId) {
		Room room = rooms.findByCode(normalizeCode(code)).orElse(null);
		if (room == null) {
			return;
		}
		room.lock().lock();
		try {
			room.players().stream().filter(p -> p.playerId().equals(playerId)).findFirst().ifPresent(player -> {
				if (room.disconnect(player, sessionId, clock.instant())) {
					announce(room, RoomEvent.Type.PLAYER_DISCONNECTED, playerId);
					log.info("PLAYER_DISCONNECTED room={} player={}", room.code(), playerId);
				}
			});
		} finally {
			room.lock().unlock();
		}
	}

	/** R-ROOM-11: the host hands the host role to another player in the room, in the lobby, between rounds or in a game. */
	public RoomInfoResponse transferHost(String code, String token, String newHostId) {
		return withRoom(code, room -> {
			RoomPlayer current = authenticate(room, token);
			requireHost(room, current.playerId());
			if (newHostId == null || newHostId.equals(current.playerId())
					|| room.players().stream().noneMatch(p -> p.playerId().equals(newHostId))) {
				throw new ValidationFailedException("the new host must be another player in this room");
			}
			room.setHost(newHostId);
			announce(room, RoomEvent.Type.HOST_CHANGED, newHostId);
			log.info("HOST_CHANGED room={} host={} reason=handed over by={}", room.code(), newHostId, current.playerId());
			return RoomMapper.info(room);
		});
	}

	/** R-ROOM-10: the host locks the room so that nobody new can join, or unlocks it again. */
	public RoomInfoResponse setLocked(String code, String token, boolean locked) {
		return withRoom(code, room -> {
			RoomPlayer player = authenticate(room, token);
			requireHost(room, player.playerId());
			if (room.isLocked() != locked) {
				room.setLocked(locked);
				announce(room, RoomEvent.Type.LOCK_CHANGED, player.playerId());
				log.info("ROOM_{} room={} by={}", locked ? "LOCKED" : "UNLOCKED", room.code(), player.playerId());
			}
			return RoomMapper.info(room);
		});
	}

	/** R-ROOM-05: gives the room to another player wherever the host has been away longer than the reconnect time. Returns how many rooms changed host. */
	public int handOverAbsentHosts() {
		int changed = 0;
		for (Room candidate : rooms.findAll()) {
			candidate.lock().lock();
			try {
				Duration grace = Duration.ofSeconds(candidate.settings().reconnectSeconds());
				if (!candidate.isClosed() && candidate.handOverAbsentHost(clock.instant(), grace)) {
					announce(candidate, RoomEvent.Type.HOST_CHANGED, candidate.hostId());
					log.info("HOST_CHANGED room={} host={} reason=absent", candidate.code(), candidate.hostId());
					changed++;
				}
			} finally {
				candidate.lock().unlock();
			}
		}
		return changed;
	}

	/** R-ROOM-06: removes rooms where nobody has been connected for 10 minutes. Returns how many were removed. */
	public int removeAbandonedRooms() {
		int removed = 0;
		for (Room candidate : rooms.findAll()) {
			candidate.lock().lock();
			try {
				if (!candidate.isClosed() && candidate.unattendedSince() != null
						&& !clock.instant().isBefore(candidate.unattendedSince().plus(UNATTENDED_LIFETIME))) {
					candidate.close();
					rooms.delete(candidate.code());
					removed++;
					log.info("ROOM_REMOVED room={} reason=abandoned", candidate.code());
				}
			} finally {
				candidate.lock().unlock();
			}
		}
		return removed;
	}

	// ---------- helpers ----------

	/** Whether the room is still there. Takes no room lock. */
	public boolean exists(String code) {
		return rooms.findByCode(normalizeCode(code)).isPresent();
	}

	/** Room codes are not case sensitive when typed. */
	public static String normalizeCode(String code) {
		return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
	}

	private void announce(Room room, RoomEvent.Type type, String playerId) {
		announce(room, type, playerId, Set.of());
	}

	/** Called while the room's lock is held, so everyone hears about changes in the order they happened. */
	private void announce(Room room, RoomEvent.Type type, String playerId, Set<String> endedSessions) {
		room.nextVersion();
		events.publishEvent(new RoomChanged(room.code(), new RoomEvent(type, playerId, RoomMapper.info(room)), endedSessions));
	}

	/** Finds the room and runs the action while holding its lock. A room that was just removed counts as not found. */
	public <T> T withRoom(String code, Function<Room, T> action) {
		Room room = rooms.findByCode(normalizeCode(code)).orElseThrow(RoomNotFoundException::new);
		room.lock().lock();
		try {
			if (room.isClosed()) {
				throw new RoomNotFoundException();
			}
			return action.apply(room);
		} finally {
			room.lock().unlock();
		}
	}

	// R-SEC-03: identity comes from the token only, never from anything the client claims.
	private RoomPlayer authenticate(Room room, String token) {
		for (RoomPlayer player : room.players()) {
			if (tokens.matches(player.tokenHash(), token)) {
				return player;
			}
		}
		throw new InvalidTokenException();
	}

	private GameSettings mergeSettings(GameSettings base, SettingsRequest request) {
		try {
			return RoomMapper.merge(base, request);
		} catch (InvalidGameSetupException invalid) {
			throw new InvalidSettingsException(invalid.getMessage());
		}
	}

	// R-ROOM-03: 1 to 20 characters once trimmed, no control characters.
	private static String cleanName(String raw) {
		String name = raw == null ? "" : raw.trim();
		if (name.isEmpty() || name.length() > MAX_NAME_LENGTH || name.chars().anyMatch(Character::isISOControl)) {
			throw new ValidationFailedException("name must be 1 to 20 characters without control characters");
		}
		return name;
	}

	private static boolean sameName(String a, String b) {
		return a.toLowerCase(Locale.ROOT).equals(b.toLowerCase(Locale.ROOT));
	}

	private String newPlayerId(Room room) {
		String id;
		do {
			byte[] bytes = new byte[4];
			random.nextBytes(bytes);
			id = "p_" + HexFormat.of().formatHex(bytes);
			final String candidate = id;
			if (room == null || room.players().stream().noneMatch(p -> p.playerId().equals(candidate))) {
				return id;
			}
		} while (true);
	}
}
