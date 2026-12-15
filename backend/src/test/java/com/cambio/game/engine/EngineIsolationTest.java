package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Guards the engine rules from CLAUDE.md section 4: no Spring, no own randomness, no real clock. */
class EngineIsolationTest {

	private static final Path ENGINE_SOURCES = Path.of("src/main/java/com/cambio/game/engine");

	private static List<Path> engineFiles() throws IOException {
		try (Stream<Path> files = Files.walk(ENGINE_SOURCES)) {
			return files.filter(p -> p.toString().endsWith(".java")).toList();
		}
	}

	private static void assertNoneContain(String... forbidden) throws IOException {
		List<Path> files = engineFiles();
		assertThat(files).as("engine source files found").isNotEmpty();
		for (Path file : files) {
			String text = Files.readString(file);
			for (String bad : forbidden) {
				assertThat(text).as("%s must not contain '%s'", file.getFileName(), bad).doesNotContain(bad);
			}
		}
	}

	@Test
	@DisplayName("R-DECK-04 the engine never creates its own randomness")
	void r_deck_04_engineUsesOnlyInjectedRandomness() throws IOException {
		assertNoneContain("new Random(", "Math.random", "ThreadLocalRandom", "SecureRandom");
	}

	@Test
	@DisplayName("Engine has no Spring imports and no real clock")
	void engine_hasNoSpringAndNoRealClock() throws IOException {
		assertNoneContain("org.springframework", "System.currentTimeMillis", "Instant.now", "LocalDateTime.now");
	}
}
