package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** H1 / R-SEC-08: points are scores only. A guard that no money concept creeps into the server code. */
class NoMoneyTest {

	private static final List<String> FORBIDDEN = List.of("wallet", "wager", "payment", "purchase", "currency", "real money",
			"payout", "withdraw", "deposit", "prize", "bitcoin", "crypto");

	/** Whole words only, so ordinary words such as "concurrency" are not mistaken for "currency". */
	private static final Pattern MONEY_WORD = Pattern.compile("\\b(" + String.join("|", FORBIDDEN) + ")\\b");

	private static boolean mentionsMoney(String text) {
		return MONEY_WORD.matcher(text.toLowerCase(Locale.ROOT)).find();
	}

	@Test
	@DisplayName("R-SEC-08 the guard flags real money words but not words that merely contain them")
	void r_sec_08_guardIsPrecise() {
		assertThat(mentionsMoney("add a Wallet to the player")).isTrue();
		assertThat(mentionsMoney("accepts payment in a foreign currency")).isTrue();
		assertThat(mentionsMoney("a prize for the winner")).isTrue();
		assertThat(mentionsMoney("one lock per room (Concurrency)")).isFalse();
		assertThat(mentionsMoney("the current player")).isFalse();
		assertThat(mentionsMoney("a real prizefighter")).isFalse();
	}

	@Test
	@DisplayName("R-SEC-08 no money concepts appear in the server code or configuration")
	void r_sec_08_noMoneyInTheCode() throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(Path.of("src/main"))) {
			files = walk.filter(Files::isRegularFile).toList();
		}
		assertThat(files).isNotEmpty();
		for (Path file : files) {
			assertThat(mentionsMoney(Files.readString(file))).as("%s must not mention money (H1: no money)", file).isFalse();
		}
	}
}
