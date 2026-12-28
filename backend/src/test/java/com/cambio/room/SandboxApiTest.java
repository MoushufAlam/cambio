package com.cambio.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/** The dev sandbox: exact cards and frozen timers under dev and test, and nothing at all in prod. */
class SandboxApiTest {

	private static final String ANY = "[null,null,null,null,null]";

	@Nested
	@SpringBootTest
	@AutoConfigureMockMvc
	@ActiveProfiles("test")
	class UnderTest {

		@Autowired
		MockMvc mvc;

		private String create() throws Exception {
			String body = "{\"hands\":[" + ANY + "," + ANY + "],\"discardTop\":\"SEVEN_HEARTS\"}";
			String response = mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.players.length()").value(2))
					.andReturn().getResponse().getContentAsString();
			return JsonPath.read(response, "$.code");
		}

		@Test
		@DisplayName("R-SEC-05 the sandbox deals a running game, past the peek, with no timer")
		void r_sec_05_sandboxStartsAtTheFirstTurn() throws Exception {
			String code = create();
			String events = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/dev/rooms/" + code + "/events"))
					.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			assertThat(events).contains("SANDBOX_START").contains("TURN_STARTED");
		}

		@Test
		@DisplayName("R-SEC-05 the next card can be chosen, and a wrong rank is refused")
		void r_sec_05_nextCard() throws Exception {
			String code = create();
			mvc.perform(post("/dev/sandbox/" + code + "/next-card").param("rank", "KING")).andExpect(status().isNoContent());
			mvc.perform(post("/dev/sandbox/" + code + "/next-card").param("rank", "JOKER")).andExpect(status().isBadRequest());
		}

		@Test
		@DisplayName("R-SEC-05 the same card picked twice is refused")
		void r_sec_05_duplicateCardRefused() throws Exception {
			String hand = "[\"QUEEN_HEARTS\",\"QUEEN_HEARTS\",null,null,null]";
			mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON)
					.content("{\"hands\":[" + hand + "," + ANY + "]}")).andExpect(status().isBadRequest());
		}

		@Test
		@DisplayName("R-SEC-05 the draw pile and the number of rounds can be chosen; a card cannot be in two places")
		void r_sec_05_chosenDrawPileAndRounds() throws Exception {
			String hands = "\"hands\":[" + ANY + "," + ANY + "]";
			String response = mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON)
					.content("{" + hands + ",\"drawPile\":[\"TWO_HEARTS\"],\"rounds\":2}"))
					.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			String code = JsonPath.read(response, "$.code");
			mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/rooms/" + code))
					.andExpect(jsonPath("$.settings.rounds").value(2));
			mvc.perform(post("/dev/sandbox/" + code + "/next-card").param("rank", "TWO")).andExpect(status().isNoContent());
			mvc.perform(post("/dev/sandbox/" + code + "/next-card").param("rank", "THREE")).andExpect(status().isBadRequest());

			mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON)
					.content("{" + hands + ",\"discardTop\":\"TWO_HEARTS\",\"drawPile\":[\"TWO_HEARTS\"]}"))
					.andExpect(status().isBadRequest());
		}

		@Test
		@DisplayName("R-SEC-05 the sandbox can show every hand, for checking the logic by eye")
		void r_sec_05_sandboxShowsTheCards() throws Exception {
			String mine = "[\"QUEEN_HEARTS\",\"KING_CLUBS\",\"ACE_SPADES\",\"JACK_DIAMONDS\",\"ACE_HEARTS\"]";
			String response = mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON)
					.content("{\"hands\":[" + mine + "," + ANY + "]}")).andReturn().getResponse().getContentAsString();
			String code = JsonPath.read(response, "$.code");
			String first = JsonPath.read(response, "$.players[0].playerId");

			mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/dev/sandbox/" + code + "/cards"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.hands['" + first + "'].length()").value(5))
					.andExpect(jsonPath("$.hands['" + first + "'][0].slot").value(1))
					.andExpect(jsonPath("$.hands['" + first + "'][0].card.rank").value("QUEEN"))
					.andExpect(jsonPath("$.hands['" + first + "'][1].card.suit").value("CLUBS"));
		}

		@Test
		@DisplayName("R-SEC-02 no hand can be read from a normal room")
		void r_sec_02_noCardsFromANormalRoom() throws Exception {
			String response = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
					.content("{\"name\":\"Asha\",\"settings\":{\"rounds\":1}}")).andReturn().getResponse().getContentAsString();
			String code = JsonPath.read(response, "$.code");
			mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/dev/sandbox/" + code + "/cards"))
					.andExpect(status().is4xxClientError());
		}

		@Test
		@DisplayName("R-SEC-05 sandbox controls do nothing to a normal room")
		void r_sec_05_controlsRefuseANormalRoom() throws Exception {
			String response = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
					.content("{\"name\":\"Asha\",\"settings\":{\"rounds\":1}}")).andReturn().getResponse().getContentAsString();
			String code = JsonPath.read(response, "$.code");
			mvc.perform(post("/dev/sandbox/" + code + "/next-card").param("rank", "KING")).andExpect(status().is4xxClientError());
			mvc.perform(post("/dev/sandbox/" + code + "/time-up")).andExpect(status().is4xxClientError());
		}
	}

	@Nested
	@SpringBootTest
	@AutoConfigureMockMvc
	@ActiveProfiles("prod")
	class UnderProd {

		@Test
		@DisplayName("R-SEC-05 the sandbox does not exist in prod")
		void r_sec_05_noSandboxInProd(@Autowired MockMvc mvc) throws Exception {
			mvc.perform(post("/dev/sandbox").contentType(MediaType.APPLICATION_JSON).content("{\"hands\":[" + ANY + "," + ANY + "]}"))
					.andExpect(status().isNotFound());
			mvc.perform(post("/dev/sandbox/AAAAA/time-up")).andExpect(status().isNotFound());
			mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/dev/sandbox/AAAAA/cards"))
					.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").doesNotExist());
			mvc.perform(post("/dev/sandbox/AAAAA/next-card").param("rank", "KING")).andExpect(status().isNotFound());
		}
	}
}
