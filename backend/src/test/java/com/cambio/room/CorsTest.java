package com.cambio.room;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"cambio.allowed-origins=http://good.example", "cambio.rate-limit.requests-per-minute=100000"})
@AutoConfigureMockMvc
class CorsTest {

	@Autowired
	private MockMvc mvc;

	private org.springframework.test.web.servlet.ResultActions preflight(String origin, String header) throws Exception {
		return mvc.perform(options("/api/rooms").header("Origin", origin).header("Access-Control-Request-Method", "POST")
				.header("Access-Control-Request-Headers", header));
	}

	@Test
	@DisplayName("R-SEC-03 the API answers a page from an allowed origin and tells it which headers it may send")
	void r_sec_03_allowedOriginMayCallTheApi() throws Exception {
		preflight("http://good.example", "content-type,x-player-token").andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://good.example"));
		mvc.perform(post("/api/rooms").header("Origin", "http://good.example").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Asha\",\"settings\":{\"rounds\":3}}")).andExpect(status().isCreated())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://good.example"));
	}

	@Test
	@DisplayName("R-SEC-03 a page from any other origin is refused, and no other headers are allowed")
	void r_sec_03_otherOriginsAreRefused() throws Exception {
		preflight("http://evil.example", "content-type").andExpect(status().isForbidden());
		preflight("http://good.example", "x-something-else").andExpect(status().isForbidden());
		mvc.perform(post("/api/rooms").header("Origin", "http://evil.example").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Asha\",\"settings\":{\"rounds\":3}}")).andExpect(status().isForbidden());
	}
}
