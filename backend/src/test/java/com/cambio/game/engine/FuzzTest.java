package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Plays thousands of whole games with random legal bots; every action is checked against the invariants. */
class FuzzTest {

	@Test
	@DisplayName("R-SETUP-01 fuzz: 2000 seeded games of 2 to 8 players always finish and break no invariant")
	void r_setup_01_fuzzTwoThousandGames() throws Exception {
		long started = System.nanoTime();
		int games = 0;
		long rounds = 0;
		for (long seed = 1; seed <= 2000; seed++) {
			int players = 2 + (int) (seed % 7);
			// The JSON leak check runs on every action of every game.
			Game game = GameSimulator.play(seed, players, 2, true, line -> { });
			assertThat(game.phase()).as("seed %d must reach GAME_OVER", seed).isEqualTo(Phase.GAME_OVER);
			rounds += game.roundHistory().size();
			games++;
		}
		System.out.printf("FUZZ: %d games, %d rounds scored, %.1f s%n", games, rounds, (System.nanoTime() - started) / 1e9);
		assertThat(games).isEqualTo(2000);
		assertThat(rounds).as("rounds scored across all games").isGreaterThan(3000);
	}

	@Test
	@DisplayName("R-SETUP-01 the simulator prints one readable line per action and ends with the final scores")
	void r_setup_01_simulatorOutputIsReadable() throws Exception {
		for (int players : new int[] {2, 4, 8}) {
			List<String> lines = new ArrayList<>();
			GameSimulator.play(42, players, 2, false, lines::add);

			assertThat(lines.get(0)).startsWith("Game: seed 42, " + players + " players");
			assertThat(lines.get(lines.size() - 1)).startsWith("Final scores:");
			assertThat(lines.stream().filter(l -> l.matches("\\s*\\d+  .+"))).hasSizeGreaterThan(50);
			assertThat(lines.stream().anyMatch(l -> l.contains("ROUND 1 ENDS"))).isTrue();
		}
	}

	@Test
	@DisplayName("A broken game reports its seed and how to replay it")
	void aFailureNamesTheSeed() {
		GameSimulator.SimulationFailure failure = new GameSimulator.SimulationFailure(7, 4, 2, 33, List.of("  1  p1 draws"),
				new IllegalStateException("boom"));

		assertThat(failure.getMessage()).contains("Seed 7 with 4 players", "step 33", "--seed 7 --players 4 --rounds 2", "boom", "p1 draws");
	}
}
