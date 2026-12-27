package com.cambio.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.common.exception.NameTakenException;
import com.cambio.common.exception.RoomFullException;
import com.cambio.common.exception.RoomNotFoundException;
import com.cambio.game.engine.MutableClock;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.repository.InMemoryRoomRepository;
import com.cambio.room.service.PlayerTokenService;
import com.cambio.room.service.RoomCodeGenerator;
import com.cambio.room.service.RoomService;

/** Service-level tests without Spring: concurrency, cleanup with a fake clock, code collisions and tokens. */
class RoomServiceTest {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
	private final SecureRandom random = new SecureRandom();
	private final PlayerTokenService tokens = new PlayerTokenService(random);
	private InMemoryRoomRepository repository;
	private RoomService service;

	@BeforeEach
	void setUp() {
		repository = new InMemoryRoomRepository();
		service = new RoomService(repository, new RoomCodeGenerator(random), tokens, clock, random, event -> { });
	}

	private RoomAccessResponse createRoom() {
		return service.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(3, null, null, null, null, null, null, null, null)));
	}

	// ---------- an absent host (R-ROOM-05, D-057) ----------

	private String hostOf(RoomAccessResponse room) {
		return service.getRoom(room.code()).hostId();
	}

	private RoomAccessResponse join(RoomAccessResponse room, String name) {
		return service.joinRoom(room.code(), new JoinRoomRequest(name));
	}

	private void connect(RoomAccessResponse who) {
		service.connect(who.code(), who.token(), "socket-" + who.playerId());
	}

	private void disconnect(RoomAccessResponse who) {
		service.disconnect(who.code(), who.playerId(), "socket-" + who.playerId());
	}

	@Test
	@DisplayName("R-ROOM-05 a host who stays disconnected longer than the reconnect time hands the room to the earliest connected player")
	void r_room_05_absentHostHandsTheRoomOver() {
		RoomAccessResponse asha = createRoom();
		RoomAccessResponse ravi = join(asha, "Ravi");
		RoomAccessResponse meena = join(asha, "Meena");
		connect(asha);
		connect(ravi);
		connect(meena);
		disconnect(asha);

		clock.advance(Duration.ofSeconds(59));
		assertThat(service.handOverAbsentHosts()).isZero();
		assertThat(hostOf(asha)).isEqualTo(asha.playerId());

		clock.advance(Duration.ofSeconds(2));
		assertThat(service.handOverAbsentHosts()).isEqualTo(1);
		assertThat(hostOf(asha)).isEqualTo(ravi.playerId());
	}

	@Test
	@DisplayName("R-ROOM-05 a host who comes back in time stays host")
	void r_room_05_hostBackInTimeStaysHost() {
		RoomAccessResponse asha = createRoom();
		RoomAccessResponse ravi = join(asha, "Ravi");
		connect(asha);
		connect(ravi);
		disconnect(asha);
		clock.advance(Duration.ofSeconds(30));
		connect(asha);

		clock.advance(Duration.ofMinutes(5));

		assertThat(service.handOverAbsentHosts()).isZero();
		assertThat(hostOf(asha)).isEqualTo(asha.playerId());
	}

	@Test
	@DisplayName("R-ROOM-05 after a handover the old host is a normal player when they return")
	void r_room_05_returningOldHostIsNotHostAgain() {
		RoomAccessResponse asha = createRoom();
		RoomAccessResponse ravi = join(asha, "Ravi");
		connect(asha);
		connect(ravi);
		disconnect(asha);
		clock.advance(Duration.ofSeconds(61));
		service.handOverAbsentHosts();

		connect(asha);

		assertThat(hostOf(asha)).isEqualTo(ravi.playerId());
		assertThat(service.getRoom(asha.code()).players()).hasSize(2);
	}

	@Test
	@DisplayName("R-ROOM-05 the new host is somebody who is connected; nobody connected means no change")
	void r_room_05_onlyAConnectedPlayerBecomesHost() {
		RoomAccessResponse asha = createRoom();
		RoomAccessResponse ravi = join(asha, "Ravi");
		RoomAccessResponse meena = join(asha, "Meena");
		connect(asha);
		connect(ravi);
		connect(meena);
		disconnect(asha);
		disconnect(ravi);
		clock.advance(Duration.ofSeconds(61));

		assertThat(service.handOverAbsentHosts()).isEqualTo(1);
		assertThat(hostOf(asha)).isEqualTo(meena.playerId());

		disconnect(meena);
		clock.advance(Duration.ofSeconds(61));
		assertThat(service.handOverAbsentHosts()).as("nobody is connected").isZero();
		assertThat(hostOf(asha)).isEqualTo(meena.playerId());
	}

	@Test
	@DisplayName("R-ROOM-05 a host whose page never connected at all also hands over after the time")
	void r_room_05_hostThatNeverConnectedHandsOver() {
		RoomAccessResponse asha = createRoom();
		RoomAccessResponse ravi = join(asha, "Ravi");
		connect(ravi);

		clock.advance(Duration.ofSeconds(61));

		assertThat(service.handOverAbsentHosts()).isEqualTo(1);
		assertThat(hostOf(asha)).isEqualTo(ravi.playerId());
	}

	@Test
	@DisplayName("R-ROOM-05 everyone in the room is told who the new host is, with the new room state")
	void r_room_05_handoverIsAnnounced() {
		List<Object> heard = new ArrayList<>();
		RoomService announcing = new RoomService(repository, new RoomCodeGenerator(random), tokens, clock, random, heard::add);
		RoomAccessResponse asha = announcing.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(3, null, null, null, null, null, null, null, null)));
		RoomAccessResponse ravi = announcing.joinRoom(asha.code(), new JoinRoomRequest("Ravi"));
		announcing.connect(asha.code(), asha.token(), "a");
		announcing.connect(ravi.code(), ravi.token(), "r");
		announcing.disconnect(asha.code(), asha.playerId(), "a");
		clock.advance(Duration.ofSeconds(61));
		heard.clear();

		announcing.handOverAbsentHosts();

		assertThat(heard).singleElement().satisfies(event -> {
			com.cambio.room.service.RoomChanged change = (com.cambio.room.service.RoomChanged) event;
			assertThat(change.event().type()).isEqualTo(com.cambio.room.dto.RoomEvent.Type.HOST_CHANGED);
			assertThat(change.event().playerId()).isEqualTo(ravi.playerId());
			assertThat(change.event().room().hostId()).isEqualTo(ravi.playerId());
		});
	}

	@Test
	@DisplayName("R-ROOM-11 everyone in the room is told when the host hands the role over")
	void r_room_11_handOverIsAnnounced() {
		List<Object> heard = new ArrayList<>();
		RoomService announcing = new RoomService(repository, new RoomCodeGenerator(random), tokens, clock, random, heard::add);
		RoomAccessResponse asha = announcing.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(3, null, null, null, null, null, null, null, null)));
		RoomAccessResponse ravi = announcing.joinRoom(asha.code(), new JoinRoomRequest("Ravi"));
		heard.clear();

		announcing.transferHost(asha.code(), asha.token(), ravi.playerId());

		assertThat(heard).singleElement().satisfies(event -> {
			com.cambio.room.service.RoomChanged change = (com.cambio.room.service.RoomChanged) event;
			assertThat(change.event().type()).isEqualTo(com.cambio.room.dto.RoomEvent.Type.HOST_CHANGED);
			assertThat(change.event().room().hostId()).isEqualTo(ravi.playerId());
		});
	}

	@Test
	@DisplayName("R-ROOM-05 the time is the reconnect setting of the room")
	void r_room_05_usesTheReconnectSetting() {
		RoomAccessResponse asha = service.createRoom(new CreateRoomRequest("Asha",
				new SettingsRequest(3, null, null, null, null, null, null, null, null, null, 120)));
		RoomAccessResponse ravi = join(asha, "Ravi");
		connect(asha);
		connect(ravi);
		disconnect(asha);

		clock.advance(Duration.ofSeconds(119));
		assertThat(service.handOverAbsentHosts()).isZero();
		clock.advance(Duration.ofSeconds(2));
		assertThat(service.handOverAbsentHosts()).isEqualTo(1);
	}

	// ---------- capacity under concurrency ----------

	@Test
	@DisplayName("R-SETUP-02 20 threads join an 8-seat room at once: exactly 8 players end up in it and 13 are refused as full")
	void r_setup_02_twentyThreadsJoinAnEightSeatRoom() throws Exception {
		for (int round = 0; round < 25; round++) {
			String code = createRoom().code();
			AtomicInteger joined = new AtomicInteger();
			AtomicInteger full = new AtomicInteger();
			ExecutorService pool = Executors.newFixedThreadPool(20);
			CountDownLatch go = new CountDownLatch(1);
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < 20; i++) {
				String name = "P" + i;
				futures.add(pool.submit(() -> {
					go.await();
					try {
						service.joinRoom(code, new JoinRoomRequest(name));
						joined.incrementAndGet();
					} catch (RoomFullException e) {
						full.incrementAndGet();
					}
					return null;
				}));
			}
			go.countDown();
			for (Future<?> f : futures) {
				f.get();
			}
			pool.shutdown();

			assertThat(joined.get()).as("joins that succeeded (the host already holds one seat)").isEqualTo(7);
			assertThat(full.get()).isEqualTo(13);
			assertThat(service.getRoom(code).players()).hasSize(8);
		}
	}

	@Test
	@DisplayName("R-ROOM-03 20 threads join with the same name at once: exactly one gets it")
	void r_room_03_sameNameAtOnceOnlyOneWins() throws Exception {
		String code = createRoom().code();
		AtomicInteger joined = new AtomicInteger();
		AtomicInteger taken = new AtomicInteger();
		ExecutorService pool = Executors.newFixedThreadPool(20);
		CountDownLatch go = new CountDownLatch(1);
		List<Future<?>> futures = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			futures.add(pool.submit(() -> {
				go.await();
				try {
					service.joinRoom(code, new JoinRoomRequest("Ravi"));
					joined.incrementAndGet();
				} catch (NameTakenException e) {
					taken.incrementAndGet();
				}
				return null;
			}));
		}
		go.countDown();
		for (Future<?> f : futures) {
			f.get();
		}
		pool.shutdown();

		assertThat(joined.get()).isEqualTo(1);
		assertThat(taken.get()).isEqualTo(19);
	}

	// ---------- cleanup ----------

	@Test
	@DisplayName("R-ROOM-06 a room with no players is removed after 10 minutes, not before")
	void r_room_06_emptyRoomIsRemovedAfterTenMinutes() {
		RoomAccessResponse host = createRoom();
		service.leaveRoom(host.code(), host.token());

		clock.advance(Duration.ofMinutes(9).plusSeconds(59));
		assertThat(service.removeAbandonedRooms()).isZero();
		assertThat(service.getRoom(host.code()).players()).isEmpty();

		clock.advance(Duration.ofSeconds(1));
		assertThat(service.removeAbandonedRooms()).isEqualTo(1);
		assertThatThrownBy(() -> service.getRoom(host.code())).isInstanceOf(RoomNotFoundException.class);
	}

	@Test
	@DisplayName("R-ROOM-06 a room stays as long as one player is connected, and goes 10 minutes after the last one disconnects")
	void r_room_06_connectedRoomStays() {
		RoomAccessResponse host = createRoom();
		RoomAccessResponse ravi = service.joinRoom(host.code(), new JoinRoomRequest("Ravi"));
		service.connect(host.code(), host.token(), "s1");
		service.connect(host.code(), ravi.token(), "s2");
		service.disconnect(host.code(), host.playerId(), "s1");

		clock.advance(Duration.ofHours(5));
		assertThat(service.removeAbandonedRooms()).isZero();

		service.disconnect(host.code(), ravi.playerId(), "s2");
		clock.advance(Duration.ofMinutes(9));
		assertThat(service.removeAbandonedRooms()).isZero();
		clock.advance(Duration.ofMinutes(1));
		assertThat(service.removeAbandonedRooms()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-ROOM-06 players who never connect do not keep a room alive, but a new player restarts the 10 minutes")
	void r_room_06_joiningRestartsTheWait() {
		RoomAccessResponse host = createRoom();
		clock.advance(Duration.ofMinutes(8));
		service.joinRoom(host.code(), new JoinRoomRequest("Ravi"));

		clock.advance(Duration.ofMinutes(8));
		assertThat(service.removeAbandonedRooms()).isZero();
		clock.advance(Duration.ofMinutes(2));
		assertThat(service.removeAbandonedRooms()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-ROOM-06 when the only connected player leaves, the 10 minutes start")
	void r_room_06_leavingStartsTheWait() {
		RoomAccessResponse host = createRoom();
		service.joinRoom(host.code(), new JoinRoomRequest("Ravi"));
		service.connect(host.code(), host.token(), "s1");
		clock.advance(Duration.ofHours(1));

		service.leaveRoom(host.code(), host.token());

		clock.advance(Duration.ofMinutes(10));
		assertThat(service.removeAbandonedRooms()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-ROOM-06 a room removed during cleanup cannot be joined any more")
	void r_room_06_removedRoomCannotBeJoined() {
		RoomAccessResponse host = createRoom();
		service.leaveRoom(host.code(), host.token());
		clock.advance(Duration.ofMinutes(11));
		service.removeAbandonedRooms();

		assertThatThrownBy(() -> service.joinRoom(host.code(), new JoinRoomRequest("Ravi"))).isInstanceOf(RoomNotFoundException.class);
	}

	// ---------- codes and tokens ----------

	@Test
	@DisplayName("R-ROOM-02 codes are 5 characters from an alphabet without 0, O, 1, I and L")
	void r_room_02_codeAlphabet() {
		RoomCodeGenerator generator = new RoomCodeGenerator(random);
		for (int i = 0; i < 20_000; i++) {
			assertThat(generator.next()).matches("[A-HJ-KM-NP-Z2-9]{5}").doesNotContainPattern("[01OIL]");
		}
	}

	@Test
	@DisplayName("R-ROOM-02 if a generated code is already taken another one is drawn")
	void r_room_02_collisionsAreRetried() {
		RoomCodeGenerator sameThenNew = new RoomCodeGenerator(random) {
			private int calls;

			@Override
			public String next() {
				return calls++ < 3 ? "AAAAA" : "BBBBB";
			}
		};
		RoomService svc = new RoomService(repository, sameThenNew, tokens, clock, random, event -> { });
		SettingsRequest settings = new SettingsRequest(3, null, null, null, null, null, null, null, null);

		String first = svc.createRoom(new CreateRoomRequest("Asha", settings)).code();
		String second = svc.createRoom(new CreateRoomRequest("Dev", settings)).code();

		assertThat(first).isEqualTo("AAAAA");
		assertThat(second).isEqualTo("BBBBB");
	}

	@Test
	@DisplayName("R-ROOM-03 tokens are 128 random bits, never repeat, and are checked against a hash")
	void r_room_03_tokens() {
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < 5_000; i++) {
			String token = tokens.newToken();
			assertThat(token).matches("[A-Za-z0-9_-]{22}");
			assertThat(seen.add(token)).isTrue();
		}
		String token = tokens.newToken();
		byte[] hash = tokens.hash(token);

		assertThat(hash).hasSize(32);
		assertThat(tokens.matches(hash, token)).isTrue();
		assertThat(tokens.matches(hash, token + "x")).isFalse();
		assertThat(tokens.matches(hash, tokens.newToken())).isFalse();
		assertThat(tokens.matches(hash, null)).isFalse();
		assertThat(new String(hash, java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain(token);
	}
}
