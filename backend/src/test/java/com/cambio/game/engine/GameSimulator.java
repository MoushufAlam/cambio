package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Consumer;

import com.cambio.game.engine.GameEvent.PenaltyCardDealt;
import com.cambio.game.engine.GameEvent.PenaltyPointsGiven;
import com.cambio.game.engine.GameEvent.PlayerMarkedAway;
import com.cambio.game.engine.GameEvent.PowerSkipped;
import com.cambio.game.engine.GameEvent.RoundScored;
import com.cambio.game.engine.GameEvent.TurnSkipped;
import com.cambio.game.engine.GameEvent.WrongStackRevealed;

/**
 * Plays a whole seeded game with random legal bots and prints it in plain words, one line per action.
 * It is a developer tool: it shows hidden cards on purpose. Run it from backend/ after "./mvnw test-compile":
 * <pre>java -cp "target/classes;target/test-classes" com.cambio.game.engine.GameSimulator --seed 7 --players 4 --rounds 2</pre>
 * (use ":" instead of ";" on Linux or Mac).
 */
public final class GameSimulator {

	/** A game broke an invariant or got stuck. Carries what is needed to replay it. */
	static final class SimulationFailure extends RuntimeException {
		SimulationFailure(long seed, int players, int rounds, int step, List<String> tail, Throwable cause) {
			super("Seed " + seed + " with " + players + " players and " + rounds + " rounds broke at step " + step + ": "
					+ cause.getMessage() + "\nReplay: java -cp \"target/classes;target/test-classes\" com.cambio.game.engine.GameSimulator --seed "
					+ seed + " --players " + players + " --rounds " + rounds + "\nLast actions:\n  " + String.join("\n  ", tail), cause);
		}
	}

	private static final int STEP_LIMIT = 20_000;

	private GameSimulator() {
	}

	public static void main(String[] args) throws Exception {
		long seed = 1;
		int players = 4;
		int rounds = 2;
		for (int i = 0; i + 1 < args.length; i += 2) {
			switch (args[i]) {
				case "--seed" -> seed = Long.parseLong(args[i + 1]);
				case "--players" -> players = Integer.parseInt(args[i + 1]);
				case "--rounds" -> rounds = Integer.parseInt(args[i + 1]);
				default -> throw new IllegalArgumentException("Unknown option " + args[i] + " (use --seed, --players, --rounds)");
			}
		}
		play(seed, players, rounds, false, System.out::println);
	}

	/** Plays one game to the end. With audit on, every player's JSON is also checked for leaks after each action. */
	static Game play(long seed, int players, int rounds, boolean audit, Consumer<String> out) throws Exception {
		SplittableRandom setupRandom = new SplittableRandom(seed);
		GameSettings settings = new GameSettings(rounds, 1 + (int) (seed % 2), 8, 5, 12, 60, 20, 10, 50,
				Seating.values()[(int) (seed % 3)]);
		Game game = GameSetup.create(GameFixture.ids(players), settings, setupRandom);
		GameEngine engine = new GameEngine(new SplittableRandom(seed + 1000));
		RandomLegalBot bot = new RandomLegalBot(engine, new SplittableRandom(seed * 7919 + 1));
		SimInvariants invariants = new SimInvariants();
		LeakAuditor auditor = audit ? new LeakAuditor() : null;
		List<String> tail = new ArrayList<>();
		int step = 0;
		out.accept("Game: seed " + seed + ", " + players + " players, " + rounds + " rounds, Cambio after " + settings.minCircles() + " full circle(s), seating " + settings.seating());
		out.accept("Round 1: " + game.currentPlayer().playerId() + " starts; the discard pile starts with the " + CardText.of(game.discardTop()));
		if (auditor != null) {
			auditor.roundDealt(game);
		}
		try {
			while (game.phase() != Phase.GAME_OVER) {
				if (++step > STEP_LIMIT) {
					throw new IllegalStateException("the game did not finish within " + STEP_LIMIT + " actions");
				}
				RandomLegalBot.Step result = bot.next(game);
				String line = String.format("%4d  %s%s", step, result.description(), notable(result.events()));
				out.accept(line);
				tail.add(line);
				if (tail.size() > 25) {
					tail.remove(0);
				}
				invariants.afterAction(game, result.events());
				if (auditor != null) {
					if (result.events().stream().anyMatch(e -> e instanceof GameEvent.RoundStarted)) {
						auditor.roundDealt(game);
					}
					auditor.afterAction(game, result.events());
				}
			}
		} catch (Exception | Error failure) {
			throw new SimulationFailure(seed, players, rounds, step, tail, failure);
		}
		out.accept("Final scores: " + game.finalStandings());
		return game;
	}

	/** The results of an action worth a few words. */
	private static String notable(List<GameEvent> events) {
		List<String> parts = new ArrayList<>();
		for (GameEvent event : events) {
			switch (event) {
				case WrongStackRevealed e -> parts.add("WRONG, everyone sees the " + CardText.of(e.card()));
				case PenaltyCardDealt e -> parts.add(e.playerId() + " gets penalty card in slot " + e.slot());
				case PenaltyPointsGiven e -> parts.add(e.playerId() + " gets " + e.points() + " penalty points (no card left)");
				case TurnSkipped e -> parts.add(e.playerId() + "'s turn is skipped (" + e.reason().name().toLowerCase() + ")");
				case PlayerMarkedAway e -> parts.add(e.playerId() + " is now away");
				case PowerSkipped e -> parts.add("power not used (" + e.reason().name().toLowerCase() + ")");
				case RoundScored e -> parts.add(roundText(e.summary()));
				default -> {
				}
			}
		}
		return parts.isEmpty() ? "" : "   => " + String.join("; ", parts);
	}

	private static String roundText(RoundSummary summary) {
		StringBuilder text = new StringBuilder("ROUND " + summary.roundNumber() + " ENDS (" + summary.cause().name().toLowerCase().replace('_', ' ')
				+ " by " + summary.callerId() + ", " + (summary.callerCorrect() ? "correct" : "wrong") + "): ");
		summary.players().forEach(p -> text.append(p.playerId()).append(p.left() ? " left" : " " + p.roundScore() + " (total " + p.cumulativeScore() + ")").append(", "));
		return text.substring(0, text.length() - 2);
	}
}
