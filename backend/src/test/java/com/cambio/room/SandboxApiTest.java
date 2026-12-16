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
			mvc.perform(post("/dev/sandbox/AAAAA/next-card").param("rank", "KING")).andExpect(status().isNotFound());
		}
	}
}
