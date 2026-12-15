package com.cambio.room;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.cambio.game.engine.MutableClock;

@SpringBootTest(properties = {"cambio.rate-limit.room-creations-per-minute=2", "cambio.rate-limit.requests-per-minute=6"})
@AutoConfigureMockMvc
@Import(TestClockConfig.class)
class RateLimitTest {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private MutableClock clock;

	@Test
	@DisplayName("R-SEC-07 one address can create only a few rooms per minute and make a limited number of calls; the limit resets")
	void r_sec_07_rateLimitsPerAddress() throws Exception {
		String create = "{\"name\":\"Asha\",\"settings\":{\"rounds\":3}}";
		mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated());
		mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated());

		mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(create))
				.andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("RATE_LIMITED"));

		// The 3 creation attempts above already used 3 of the 6 calls allowed per minute.
		mvc.perform(get("/api/rooms/AAAAA")).andExpect(status().isNotFound());
		mvc.perform(get("/api/rooms/AAAAA")).andExpect(status().isNotFound());
		mvc.perform(get("/api/rooms/AAAAA")).andExpect(status().isNotFound());
		mvc.perform(get("/api/rooms/AAAAA")).andExpect(status().isTooManyRequests());

		mvc.perform(get("/api/rooms/AAAAA").with(request -> {
			request.setRemoteAddr("10.1.1.1");
			return request;
		})).andExpect(status().isNotFound());

		clock.advance(Duration.ofSeconds(61));
		mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated());
	}
}
