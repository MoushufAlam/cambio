package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** H1 / R-SEC-08: points are scores only. A guard that no money concept creeps into the server code. */
class NoMoneyTest {

	private static final List<String> FORBIDDEN = List.of("wallet", "wager", "payment", "purchase", "currency", "real money",
			"payout", "withdraw", "deposit", "prize", "bitcoin", "crypto");

	@Test
	@DisplayName("R-SEC-08 no money concepts appear in the server code or configuration")
	void r_sec_08_noMoneyInTheCode() throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(Path.of("src/main"))) {
			files = walk.filter(Files::isRegularFile).toList();
		}
		assertThat(files).isNotEmpty();
		for (Path file : files) {
			String text = Files.readString(file).toLowerCase(Locale.ROOT);
			for (String word : FORBIDDEN) {
				assertThat(text).as("%s must not mention '%s' (H1: no money)", file, word).doesNotContain(word);
			}
		}
	}
}
