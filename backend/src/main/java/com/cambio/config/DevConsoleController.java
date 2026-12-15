package com.cambio.config;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the socket test page. Exists only under the dev profile (R-SEC-05). */
@RestController
@Profile("dev")
class DevConsoleController {

	@GetMapping(value = "/dev/console", produces = MediaType.TEXT_HTML_VALUE)
	Resource console() {
		return new ClassPathResource("dev/console.html");
	}
}
