package com.cambio.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompSession;

import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.service.RoomService;
import com.jayway.jsonpath.JsonPath;

/** Real STOMP clients against the running server (step 2.2). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "cambio.allowed-origins=http://good.example")
class LobbySocketTest {

	@LocalServerPort
	private int port;
	@Autowired
	private RoomService rooms;
	@Autowired
	private SimpMessagingTemplate server;

	private final List<SocketPlayer> opened = new ArrayList<>();

	@AfterEach
	void closeSockets() {
		opened.stream().filter(p -> p.connected.isDone() && !p.connected.isCompletedExceptionally())
				.map(p -> p.connected.join()).forEach(LobbySocketTest::disconnectQuietly);
	}

	// B-0005: several tests make the server close the socket, and it can do so between any check and the disconnect.
	private static void disconnectQuietly(StompSession session) {
		try {
			if (session.isConnected()) {
				session.disconnect();
			}
		} catch (MessageDeliveryException alreadyClosedByTheServer) {
			// nothing left to close
		}
	}

	private static SettingsRequest rounds(int rounds) {
		return new SettingsRequest(rounds, null, null, null, null, null, null, null, null);
	}

	private RoomAccessResponse create() {
		return rooms.createRoom(new CreateRoomRequest("Asha", rounds(3)));
	}

	private RoomAccessResponse join(String code, String name) {
		return rooms.joinRoom(code, new JoinRoomRequest(name));
	}

	private SocketPlayer open(String room, String token) {
		SocketPlayer player = SocketPlayer.open(port, room, token, null);
		opened.add(player);
		return player;
	}

	private SocketPlayer listening(RoomAccessResponse who) throws Exception {
		return open(who.code(), who.token()).listen(who.code(), server);
	}

	private static void assertEvent(String json, String type, String playerId) {
		assertThat((String) JsonPath.read(json, "$.type")).isEqualTo(type);
		assertThat((String) JsonPath.read(json, "$.playerId")).isEqualTo(playerId);
	}

	private boolean isConnected(RoomAccessResponse who) {
		return rooms.getRoom(who.code()).players().stream().filter(p -> p.playerId().equals(who.playerId())).findFirst().orElseThrow().connected();
	}

	// ---------- connecting ----------

	@Test
	@DisplayName("R-SEC-03 a valid room and token connect, and the player counts as connected")
	void r_sec_03_validTokenConnects() throws Exception {
		RoomAccessResponse host = create();
		assertThat(isConnected(host)).isFalse();

		open(host.code().toLowerCase(), host.token()).session();

		assertThat(isConnected(host)).isTrue();
	}

	@Test
	@DisplayName("R-SEC-03 CONNECT with a bad, missing or foreign token, or an unknown room, is refused with a code")
	void r_sec_03_badConnectsAreRefused() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse other = create();

		assertThat(open(host.code(), "not-a-token").refusalCode()).isEqualTo("INVALID_TOKEN");
		assertThat(open(host.code(), null).refusalCode()).isEqualTo("INVALID_TOKEN");
		assertThat(open(host.code(), other.token()).refusalCode()).isEqualTo("INVALID_TOKEN");
		assertThat(open("ZZZZZ", host.token()).refusalCode()).isEqualTo("ROOM_NOT_FOUND");
		assertThat(open(null, null).refusalCode()).isEqualTo("ROOM_NOT_FOUND");
		assertThat(isConnected(host)).isFalse();
	}

	@Test
	@DisplayName("R-SEC-03 a page from an origin that is not on the list cannot open the socket")
	void r_sec_03_originsAreAnAllowList() throws Exception {
		RoomAccessResponse host = create();
		SocketPlayer good = SocketPlayer.open(port, host.code(), host.token(), "http://good.example");
		opened.add(good);
		good.session();

		SocketPlayer evil = SocketPlayer.open(port, host.code(), host.token(), "http://evil.example");

		assertThatThrownBy(evil::session).hasMessageContaining("403");
	}

	// ---------- destinations ----------

	@Test
	@DisplayName("R-SEC-03 a player can listen only to their own room: other rooms, wildcards and raw private queues are refused")
	void r_sec_03_foreignSubscriptionsAreRefused() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse other = create();

		for (String destination : List.of("/topic/room/" + other.code() + "/events", "/topic/room/ZZZZZ/events", "/topic/**", "/topic/room/*/events",
				"/queue/view-user123", "/queue/**", "/user/" + other.code() + ":" + other.playerId() + "/queue/view", "/user/queue/other")) {
			SocketPlayer player = open(host.code(), host.token());
			player.session().subscribe(destination, player);
			assertThat(player.refusalCode()).as(destination).isEqualTo("NOT_ALLOWED");
		}
	}

	@Test
	@DisplayName("R-SEC-03 a player cannot fake an event by sending straight to a topic or another player's queue")
	void r_sec_03_fakeEventsAreRefused() throws Exception {
		RoomAccessResponse host = create();
		SocketPlayer victim = listening(join(host.code(), "Ravi"));

		for (String destination : List.of("/topic/room/" + host.code() + "/events", "/queue/view", "/user/x/queue/view", "/app/room/ZZZZZ/command")) {
			SocketPlayer cheat = open(host.code(), host.token());
			cheat.session().send(destination, "fake".getBytes());
			assertThat(cheat.refusalCode()).as(destination).isEqualTo("NOT_ALLOWED");
		}

		rooms.updateSettings(host.code(), host.token(), rounds(4));
		String event;
		do {
			event = victim.nextEvent();
			assertThat(event).doesNotContain("fake");
		} while (!event.contains("SETTINGS_CHANGED"));
	}

	// ---------- lobby events ----------

	@Test
	@DisplayName("R-ROOM-03 two connected players both see joins, setting changes and leaves, in order, without any token")
	void r_room_03_everyoneSeesLobbyEvents() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse ravi = join(host.code(), "Ravi");
		SocketPlayer hostSocket = listening(host);
		SocketPlayer raviSocket = listening(ravi);
		assertEvent(hostSocket.nextEvent(), "PLAYER_CONNECTED", ravi.playerId());

		RoomAccessResponse meena = join(host.code(), "Meena");
		rooms.updateSettings(host.code(), host.token(), rounds(7));
		rooms.leaveRoom(host.code(), meena.token());

		for (SocketPlayer socket : List.of(hostSocket, raviSocket)) {
			String joined = socket.nextEvent();
			String changed = socket.nextEvent();
			String left = socket.nextEvent();
			assertEvent(joined, "PLAYER_JOINED", meena.playerId());
			assertThat((int) JsonPath.read(joined, "$.room.players.length()")).isEqualTo(3);
			assertEvent(changed, "SETTINGS_CHANGED", host.playerId());
			assertThat((int) JsonPath.read(changed, "$.room.settings.rounds")).isEqualTo(7);
			assertEvent(left, "PLAYER_LEFT", meena.playerId());
			assertThat((int) JsonPath.read(joined, "$.room.version")).isLessThan(JsonPath.<Integer>read(changed, "$.room.version"));
			assertThat((int) JsonPath.read(changed, "$.room.version")).isLessThan(JsonPath.<Integer>read(left, "$.room.version"));
			for (RoomAccessResponse p : List.of(host, ravi, meena)) {
				assertThat(joined + changed + left).doesNotContain(p.token());
			}
		}
	}

	@Test
	@DisplayName("R-ROOM-05 when the host leaves, the others hear it and who the new host is, and the old socket is cut off")
	void r_room_05_hostChangeIsAnnounced() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse ravi = join(host.code(), "Ravi");
		SocketPlayer hostSocket = listening(host);
		SocketPlayer raviSocket = listening(ravi);

		rooms.leaveRoom(host.code(), host.token());

		assertEvent(raviSocket.nextEvent(), "PLAYER_LEFT", host.playerId());
		String changed = raviSocket.nextEvent();
		assertEvent(changed, "HOST_CHANGED", ravi.playerId());
		assertThat((String) JsonPath.read(changed, "$.room.hostId")).isEqualTo(ravi.playerId());
		hostSocket.awaitClosed();
		assertThat(open(host.code(), host.token()).refusalCode()).isEqualTo("INVALID_TOKEN");
	}

	@Test
	@DisplayName("R-ROOM-04 a lost connection is announced, the seat stays, and the same token brings the player back")
	void r_room_04_disconnectAndReconnect() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse ravi = join(host.code(), "Ravi");
		SocketPlayer raviSocket = open(ravi.code(), ravi.token());
		raviSocket.session();
		SocketPlayer hostSocket = listening(host);

		raviSocket.session().disconnect();

		String gone = hostSocket.nextEvent();
		assertEvent(gone, "PLAYER_DISCONNECTED", ravi.playerId());
		assertThat((int) JsonPath.read(gone, "$.room.players.length()")).isEqualTo(2);
		assertThat((boolean) JsonPath.read(gone, "$.room.players[1].connected")).isFalse();

		open(ravi.code(), ravi.token()).session();

		String back = hostSocket.nextEvent();
		assertEvent(back, "PLAYER_CONNECTED", ravi.playerId());
		assertThat((boolean) JsonPath.read(back, "$.room.players[1].connected")).isTrue();
	}

	@Test
	@DisplayName("R-ROOM-04 a player with two tabs is disconnected only when the last tab closes")
	void r_room_04_twoTabsCountAsOnePlayer() throws Exception {
		RoomAccessResponse host = create();
		RoomAccessResponse ravi = join(host.code(), "Ravi");
		SocketPlayer hostSocket = listening(host);
		SocketPlayer tab1 = open(ravi.code(), ravi.token());
		tab1.session();
		assertEvent(hostSocket.nextEvent(), "PLAYER_CONNECTED", ravi.playerId());
		SocketPlayer tab2 = open(ravi.code(), ravi.token());
		tab2.session();

		tab1.session().disconnect();
		tab2.session().disconnect();

		assertEvent(hostSocket.nextEvent(), "PLAYER_DISCONNECTED", ravi.playerId());
		rooms.updateSettings(host.code(), host.token(), rounds(4));
		assertEvent(hostSocket.nextEvent(), "SETTINGS_CHANGED", host.playerId());
		assertThat(hostSocket.hasNoEvents()).isTrue();
	}
}
