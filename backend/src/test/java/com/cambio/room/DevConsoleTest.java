package com.cambio.room;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** R-SEC-05: the dev console exists under the dev profile only. */
class DevConsoleTest {

	@Nested
	@SpringBootTest
	@AutoConfigureMockMvc
	@ActiveProfiles("dev")
	class UnderDev {
		@Test
		@DisplayName("R-SEC-05 the dev console is served under dev")
		void r_sec_05_consoleExistsInDev(@Autowired MockMvc mvc) throws Exception {
			mvc.perform(get("/dev/console")).andExpect(status().isOk());
		}
	}

	@Nested
	@SpringBootTest
	@AutoConfigureMockMvc
	@ActiveProfiles("prod")
	class UnderProd {
		@Test
		@DisplayName("R-SEC-05 the dev console does not exist in prod, under any of its paths")
		void r_sec_05_noConsoleInProd(@Autowired MockMvc mvc) throws Exception {
			mvc.perform(get("/dev/console")).andExpect(status().isNotFound());
			mvc.perform(get("/dev/console.html")).andExpect(status().isNotFound());
			mvc.perform(get("/dev/rooms/AAAAA/events")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").doesNotExist());
		}
	}
}
