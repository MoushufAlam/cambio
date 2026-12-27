package com.cambio.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.cambio.room.model.RoomState;
import com.cambio.room.repository.RoomRepository;
import com.jayway.jsonpath.JsonPath;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@SpringBootTest(properties = {"cambio.rate-limit.room-creations-per-minute=10000", "cambio.rate-limit.requests-per-minute=100000"})
@AutoConfigureMockMvc
@Import(TestClockConfig.class)
class RoomApiTest {

	private static final String CODE_PATTERN = "[A-HJ-KM-NP-Z2-9]{5}";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private RoomRepository repository;

	private ListAppender<ILoggingEvent> logs;

	@BeforeEach
	void captureLogs() {
		logs = new ListAppender<>();
		logs.start();
		((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(logs);
	}

	@AfterEach
	void stopCapturingLogs() {
		((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).detachAppender(logs);
	}

	private record Access(String code, String playerId, String token) {
	}

	private ResultActions post(String url, String json) throws Exception {
		return mvc.perform(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private Access create(String name, int rounds) throws Exception {
		String body = post("/api/rooms", "{\"name\":\"" + name + "\",\"settings\":{\"rounds\":" + rounds + "}}")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return new Access(JsonPath.read(body, "$.code"), JsonPath.read(body, "$.playerId"), JsonPath.read(body, "$.token"));
	}

	private Access join(String code, String name) throws Exception {
		String body = post("/api/rooms/" + code + "/join", "{\"name\":\"" + name + "\"}")
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return new Access(JsonPath.read(body, "$.code"), JsonPath.read(body, "$.playerId"), JsonPath.read(body, "$.token"));
	}

	private ResultActions info(String code) throws Exception {
		return mvc.perform(get("/api/rooms/" + code));
	}

	private ResultActions updateSettings(Access who, String json) throws Exception {
		return mvc.perform(put("/api/rooms/" + who.code() + "/settings").header("X-Player-Token", who.token())
				.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	// ---------- create ----------

	@Test
	@DisplayName("R-ROOM-01 a host creates a room and gets a 5-character code, their id and a secret token")
	void r_room_01_hostCreatesARoom() throws Exception {
		Access host = create("Asha", 3);

		assertThat(host.code()).matches(CODE_PATTERN);
		assertThat(host.playerId()).startsWith("p_");
		assertThat(host.token()).hasSize(22);
		info(host.code()).andExpect(status().isOk())
				.andExpect(jsonPath("$.code").value(host.code()))
				.andExpect(jsonPath("$.state").value("LOBBY"))
				.andExpect(jsonPath("$.hostId").value(host.playerId()))
				.andExpect(jsonPath("$.capacity").value(8))
				.andExpect(jsonPath("$.players.length()").value(1))
				.andExpect(jsonPath("$.players[0].name").value("Asha"))
				.andExpect(jsonPath("$.players[0].host").value(true))
				.andExpect(jsonPath("$.settings.rounds").value(3))
				.andExpect(jsonPath("$.settings.peekSeconds").value(8))
				.andExpect(jsonPath("$.settings.stackSeconds").value(5))
				.andExpect(jsonPath("$.settings.powerSeconds").value(12))
				.andExpect(jsonPath("$.settings.turnSeconds").value(60));
	}

	@Test
	@DisplayName("R-ROOM-01 the host's own settings are kept and the others take their defaults")
	void r_room_01_hostSettingsAreKept() throws Exception {
		String body = post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":7,\"turnSeconds\":0,\"minCircles\":2,\"powerSeconds\":20}}")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String code = JsonPath.read(body, "$.code");

		info(code).andExpect(jsonPath("$.settings.rounds").value(7)).andExpect(jsonPath("$.settings.turnSeconds").value(0))
				.andExpect(jsonPath("$.settings.minCircles").value(2)).andExpect(jsonPath("$.settings.powerSeconds").value(20))
				.andExpect(jsonPath("$.settings.peekSeconds").value(8));
	}

	@Test
	@DisplayName("R-SETUP-05 the number of rounds is required and must be at least 1; any larger number is fine")
	void r_setup_05_roundsRequiredAndNotCapped() throws Exception {
		post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{}}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		post("/api/rooms", "{\"name\":\"Asha\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":0}}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":500}}").andExpect(status().isCreated());
	}

	@Test
	@DisplayName("R-ROOM-01 settings outside their ranges are refused with INVALID_SETTINGS and the reason")
	void r_room_01_settingsRangesAreChecked() throws Exception {
		for (String bad : List.of("\"peekSeconds\":2", "\"peekSeconds\":16", "\"stackSeconds\":11", "\"powerSeconds\":4",
				"\"powerSeconds\":31", "\"minCircles\":3", "\"turnSeconds\":-1", "\"wrongCambioPenalty\":-5")) {
			post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":3," + bad + "}}")
					.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_SETTINGS"))
					.andExpect(jsonPath("$.detail").isNotEmpty());
		}
	}

	@Test
	@DisplayName("R-SEC-07 a body that is not valid JSON is refused with BAD_REQUEST and no internal text")
	void r_sec_07_malformedBodyIsRefused() throws Exception {
		String body = post("/api/rooms", "{not json").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST")).andReturn().getResponse().getContentAsString();

		assertThat(body).doesNotContain("Exception").doesNotContain("at com.");
	}

	@Test
	@DisplayName("R-SETUP-07 a new room draws the seats at the start unless the host says otherwise")
	void r_setup_07_roomDefaultsToRandomStart() throws Exception {
		Access host = create("Asha", 3);

		info(host.code()).andExpect(jsonPath("$.settings.seating").value("RANDOM_START"));
	}

	@Test
	@DisplayName("R-SETUP-07 the host picks the seating when creating and changes it before the game or between rounds")
	void r_setup_07_hostPicksTheSeating() throws Exception {
		String body = post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":3,\"seating\":\"JOIN_ORDER\"}}")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		Access host = new Access(JsonPath.read(body, "$.code"), JsonPath.read(body, "$.playerId"), JsonPath.read(body, "$.token"));
		info(host.code()).andExpect(jsonPath("$.settings.seating").value("JOIN_ORDER"));

		updateSettings(host, "{\"seating\":\"RANDOM_EACH_ROUND\"}").andExpect(status().isOk())
				.andExpect(jsonPath("$.settings.seating").value("RANDOM_EACH_ROUND")).andExpect(jsonPath("$.settings.rounds").value(3));
		updateSettings(host, "{\"rounds\":4}").andExpect(jsonPath("$.settings.seating").value("RANDOM_EACH_ROUND"));
	}

	@Test
	@DisplayName("R-SETUP-07 an unknown seating name is refused with INVALID_SETTINGS; only the host may change it; not during a round")
	void r_setup_07_seatingIsChecked() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");

		post("/api/rooms", "{\"name\":\"Asha\",\"settings\":{\"rounds\":3,\"seating\":\"BY_HEIGHT\"}}")
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_SETTINGS"));
		updateSettings(host, "{\"seating\":\"nope\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_SETTINGS"));
		updateSettings(ravi, "{\"seating\":\"JOIN_ORDER\"}").andExpect(status().isForbidden());
		repository.findByCode(host.code()).orElseThrow().setState(RoomState.PLAYING);
		updateSettings(host, "{\"seating\":\"JOIN_ORDER\"}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SETTINGS_LOCKED"));
		info(host.code()).andExpect(jsonPath("$.settings.seating").value("RANDOM_START"));
	}

	@Test
	@DisplayName("R-ROOM-10 the host locks the room: nobody new can join, until it is unlocked; people already in are not affected")
	void r_room_10_hostLocksTheRoom() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");
		info(host.code()).andExpect(jsonPath("$.locked").value(false));

		lock(host, true).andExpect(status().isOk()).andExpect(jsonPath("$.locked").value(true));
		info(host.code()).andExpect(jsonPath("$.locked").value(true)).andExpect(jsonPath("$.players.length()").value(2));
		post("/api/rooms/" + host.code() + "/join", "{\"name\":\"Stranger\"}")
				.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ROOM_LOCKED"));

		lock(host, false).andExpect(jsonPath("$.locked").value(false));
		join(host.code(), "Meena");
		info(host.code()).andExpect(jsonPath("$.players.length()").value(3));
		assertThat(ravi.token()).isNotBlank();
	}

	@Test
	@DisplayName("R-ROOM-10 only the host can lock the room, and a token is required")
	void r_room_10_onlyTheHostLocks() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");

		lock(ravi, true).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_HOST"));
		mvc.perform(put("/api/rooms/" + host.code() + "/lock").contentType(MediaType.APPLICATION_JSON).content("{\"locked\":true}"))
				.andExpect(status().isUnauthorized());
		info(host.code()).andExpect(jsonPath("$.locked").value(false));
	}

	@Test
	@DisplayName("R-ROOM-04 the host can set how long the table waits for a dropped player, from 30 to 600 seconds")
	void r_room_04_hostSetsTheReconnectTime() throws Exception {
		Access host = create("Asha", 3);
		info(host.code()).andExpect(jsonPath("$.settings.reconnectSeconds").value(60));

		updateSettings(host, "{\"reconnectSeconds\":120}").andExpect(status().isOk()).andExpect(jsonPath("$.settings.reconnectSeconds").value(120));
		updateSettings(host, "{\"reconnectSeconds\":10}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_SETTINGS"));
		updateSettings(host, "{\"reconnectSeconds\":601}").andExpect(status().isBadRequest());
		info(host.code()).andExpect(jsonPath("$.settings.reconnectSeconds").value(120));
	}

	@Test
	@DisplayName("R-ROOM-11 the host hands the host role to another player, who can then act as host; the old host cannot")
	void r_room_11_hostHandsTheRoleOver() throws Exception {
		Access asha = create("Asha", 3);
		Access ravi = join(asha.code(), "Ravi");

		makeHost(asha, ravi.playerId()).andExpect(status().isOk()).andExpect(jsonPath("$.hostId").value(ravi.playerId()));

		info(asha.code()).andExpect(jsonPath("$.hostId").value(ravi.playerId()));
		lock(asha, true).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_HOST"));
		lock(ravi, true).andExpect(status().isOk());
		makeHost(asha, asha.playerId()).andExpect(status().isForbidden());
		makeHost(ravi, asha.playerId()).andExpect(status().isOk()).andExpect(jsonPath("$.hostId").value(asha.playerId()));
	}

	@Test
	@DisplayName("R-ROOM-11 only the host can hand over, with a token, and only to another player who is in the room")
	void r_room_11_onlyTheHostToAnotherPlayer() throws Exception {
		Access asha = create("Asha", 3);
		Access ravi = join(asha.code(), "Ravi");
		Access other = create("Zed", 3);

		makeHost(ravi, ravi.playerId()).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_HOST"));
		makeHost(asha, asha.playerId()).andExpect(status().isBadRequest());
		makeHost(asha, other.playerId()).andExpect(status().isBadRequest());
		makeHost(asha, "nobody").andExpect(status().isBadRequest());
		mvc.perform(put("/api/rooms/" + asha.code() + "/host").contentType(MediaType.APPLICATION_JSON).content("{\"playerId\":\"" + ravi.playerId() + "\"}"))
				.andExpect(status().isUnauthorized());
		info(asha.code()).andExpect(jsonPath("$.hostId").value(asha.playerId()));
	}

	private ResultActions makeHost(Access who, String newHostId) throws Exception {
		return mvc.perform(put("/api/rooms/" + who.code() + "/host").header("X-Player-Token", who.token())
				.contentType(MediaType.APPLICATION_JSON).content("{\"playerId\":\"" + newHostId + "\"}"));
	}

	private ResultActions lock(Access who, boolean locked) throws Exception {
		return mvc.perform(put("/api/rooms/" + who.code() + "/lock").header("X-Player-Token", who.token())
				.contentType(MediaType.APPLICATION_JSON).content("{\"locked\":" + locked + "}"));
	}

	// ---------- join ----------

	@Test
	@DisplayName("R-ROOM-03 a player joins with a name and a code and gets their own token; the lobby shows both players")
	void r_room_03_playerJoins() throws Exception {
		Access host = create("Asha", 3);

		Access ravi = join(host.code(), "Ravi");

		assertThat(ravi.playerId()).isNotEqualTo(host.playerId());
		assertThat(ravi.token()).isNotEqualTo(host.token());
		info(host.code()).andExpect(jsonPath("$.players.length()").value(2))
				.andExpect(jsonPath("$.players[1].name").value("Ravi")).andExpect(jsonPath("$.players[1].host").value(false));
	}

	@Test
	@DisplayName("R-ROOM-03 names are trimmed and must be 1 to 20 characters; blank, too long and control characters are refused")
	void r_room_03_nameRules() throws Exception {
		Access host = create("  Asha  ", 3);
		info(host.code()).andExpect(jsonPath("$.players[0].name").value("Asha"));

		for (String bad : List.of("", "   ", "123456789012345678901", "bad\\u0007name")) {
			post("/api/rooms/" + host.code() + "/join", "{\"name\":\"" + bad + "\"}")
					.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		}
		join(host.code(), "12345678901234567890");
	}

	@Test
	@DisplayName("R-ROOM-03 two players cannot use the same name in a room, whatever the letter case")
	void r_room_03_duplicateNameIsRefused() throws Exception {
		Access host = create("Asha", 3);

		post("/api/rooms/" + host.code() + "/join", "{\"name\":\"ASHA\"}")
				.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NAME_TAKEN"));
		join(host.code(), "Ravi");
		post("/api/rooms/" + host.code() + "/join", "{\"name\":\" ravi \"}")
				.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NAME_TAKEN"));
	}

	@Test
	@DisplayName("R-ROOM-02 an unknown code gives ROOM_NOT_FOUND; a code typed in lower case still finds its room")
	void r_room_02_unknownAndLowerCaseCodes() throws Exception {
		Access host = create("Asha", 3);

		post("/api/rooms/ZZZZZ/join", "{\"name\":\"Ravi\"}").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ROOM_NOT_FOUND"));
		info("ZZZZZ").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ROOM_NOT_FOUND"));
		info(host.code().toLowerCase()).andExpect(status().isOk());
		join(host.code().toLowerCase(), "Ravi");
	}

	@Test
	@DisplayName("R-SETUP-02 the 9th player is refused with ROOM_FULL; the room keeps its 8 players")
	void r_setup_02_ninthPlayerIsRefused() throws Exception {
		Access host = create("Asha", 3);
		for (int i = 2; i <= 8; i++) {
			join(host.code(), "Player" + i);
		}

		post("/api/rooms/" + host.code() + "/join", "{\"name\":\"Player9\"}")
				.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ROOM_FULL"));

		info(host.code()).andExpect(jsonPath("$.players.length()").value(8));
	}

	@Test
	@DisplayName("R-ROOM-04 nobody can join once the game has started")
	void r_room_04_noJoinAfterStart() throws Exception {
		Access host = create("Asha", 3);
		repository.findByCode(host.code()).orElseThrow().setState(RoomState.PLAYING);

		post("/api/rooms/" + host.code() + "/join", "{\"name\":\"Ravi\"}")
				.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GAME_ALREADY_STARTED"));
	}

	// ---------- leave ----------

	@Test
	@DisplayName("R-ROOM-05 when the host leaves, the player who joined earliest becomes host")
	void r_room_05_hostLeavesAndTheEarliestPlayerTakesOver() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");
		join(host.code(), "Meena");

		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", host.token())).andExpect(status().isNoContent());

		info(host.code()).andExpect(jsonPath("$.hostId").value(ravi.playerId())).andExpect(jsonPath("$.players.length()").value(2))
				.andExpect(jsonPath("$.players[0].host").value(true)).andExpect(jsonPath("$.players[0].name").value("Ravi"));
	}

	@Test
	@DisplayName("R-ROOM-05 a player who left cannot act again with the old token")
	void r_room_05_oldTokenStopsWorking() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");
		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", ravi.token())).andExpect(status().isNoContent());

		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", ravi.token()))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	@DisplayName("R-ROOM-05 the last player leaving empties the room; it can still be looked up until it is cleaned up")
	void r_room_05_lastPlayerLeaves() throws Exception {
		Access host = create("Asha", 3);

		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", host.token())).andExpect(status().isNoContent());

		info(host.code()).andExpect(jsonPath("$.players.length()").value(0));
	}

	// ---------- host powers ----------

	@Test
	@DisplayName("R-ROOM-09 the host changes settings in the lobby; missing fields keep their value")
	void r_room_09_hostChangesSettings() throws Exception {
		Access host = create("Asha", 3);

		updateSettings(host, "{\"rounds\":5,\"turnSeconds\":90}").andExpect(status().isOk())
				.andExpect(jsonPath("$.settings.rounds").value(5)).andExpect(jsonPath("$.settings.turnSeconds").value(90))
				.andExpect(jsonPath("$.settings.peekSeconds").value(8));
		info(host.code()).andExpect(jsonPath("$.settings.rounds").value(5));
	}

	@Test
	@DisplayName("R-ROOM-09 only the host can change settings, and invalid values are refused")
	void r_room_09_onlyTheHostAndOnlyValidValues() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");

		updateSettings(ravi, "{\"rounds\":9}").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_HOST"));
		updateSettings(host, "{\"peekSeconds\":1}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_SETTINGS"));
		updateSettings(host, "{\"rounds\":0}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		info(host.code()).andExpect(jsonPath("$.settings.rounds").value(3));
	}

	@Test
	@DisplayName("R-ROOM-09 settings are locked during a round and open again between rounds")
	void r_room_09_settingsLockedDuringARound() throws Exception {
		Access host = create("Asha", 3);
		var room = repository.findByCode(host.code()).orElseThrow();

		room.setState(RoomState.PLAYING);
		updateSettings(host, "{\"rounds\":9}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SETTINGS_LOCKED"));

		room.setState(RoomState.BETWEEN_ROUNDS);
		updateSettings(host, "{\"rounds\":9}").andExpect(status().isOk()).andExpect(jsonPath("$.settings.rounds").value(9));
	}

	// ---------- identity ----------

	@Test
	@DisplayName("R-SEC-03 a request without a token, with a wrong token or with another room's token is refused")
	void r_sec_03_tokenIsRequired() throws Exception {
		Access host = create("Asha", 3);
		Access other = create("Dev", 3);

		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", "not-a-real-token")).andExpect(status().isUnauthorized());
		mvc.perform(put("/api/rooms/" + host.code() + "/settings").header("X-Player-Token", other.token())
				.contentType(MediaType.APPLICATION_JSON).content("{\"rounds\":9}")).andExpect(status().isUnauthorized());
		info(host.code()).andExpect(jsonPath("$.settings.rounds").value(3)).andExpect(jsonPath("$.players.length()").value(1));
	}

	@Test
	@DisplayName("R-SEC-03 a token appears only in the response to its owner: never in room info, errors or logs")
	void r_sec_03_tokenNeverLeaks() throws Exception {
		Access host = create("Asha", 3);
		Access ravi = join(host.code(), "Ravi");
		List<String> tokens = List.of(host.token(), ravi.token());
		List<String> responses = new ArrayList<>();

		responses.add(info(host.code()).andReturn().getResponse().getContentAsString());
		responses.add(post("/api/rooms/" + host.code() + "/join", "{\"name\":\"Ravi\"}").andReturn().getResponse().getContentAsString());
		responses.add(updateSettings(ravi, "{\"rounds\":9}").andReturn().getResponse().getContentAsString());
		responses.add(mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", "x" + ravi.token()))
				.andReturn().getResponse().getContentAsString());
		mvc.perform(MockMvcRequestBuilders.post("/api/rooms/" + host.code() + "/leave").header("X-Player-Token", ravi.token())).andExpect(status().isNoContent());

		for (String token : tokens) {
			responses.forEach(body -> assertThat(body).doesNotContain(token));
			logs.list.forEach(event -> assertThat(event.getFormattedMessage()).doesNotContain(token));
		}
		assertThat(logs.list).as("the actions were logged").isNotEmpty();
		assertThat(logs.list.stream().map(ILoggingEvent::getFormattedMessage)).anyMatch(m -> m.startsWith("PLAYER_JOINED"));
	}

	@Test
	@DisplayName("R-SEC-03 the lobby info lists names and ids only")
	void r_sec_03_lobbyInfoHasNoSecrets() throws Exception {
		Access host = create("Asha", 3);
		join(host.code(), "Ravi");

		info(host.code()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("token"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Hash"))));
	}
}
