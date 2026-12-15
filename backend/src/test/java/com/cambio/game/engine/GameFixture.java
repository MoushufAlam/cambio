package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Test helper: creates games with a known table so scenarios are exact. */
public final class GameFixture {

	private GameFixture() {
	}

	/** Player ids p1, p2, ... pN in seat order. */
	public static List<String> ids(int count) {
		List<String> ids = new ArrayList<>();
		for (int i = 1; i <= count; i++) {
			ids.add("p" + i);
		}
		return ids;
	}

	/** A normally shuffled game, repeatable through the seed. */
	public static Game withPlayers(int count, long seed) {
		return GameSetup.create(ids(count), GameSettings.defaults(3), new SplittableRandom(seed));
	}

	/** A game dealt from an exact deck: the first code is the top card. */
	public static Game withDeck(int count, long starterSeed, String... topFirstCodes) {
		return GameSetup.create(ids(count), GameSettings.defaults(3), DeckBuilder.of(topFirstCodes),
				new SplittableRandom(starterSeed));
	}

	/** A game from an exact deck where the seat at starterIndex (0-based) takes the first turn. */
	public static Game withDeckStartingAt(int count, int starterIndex, String... topFirstCodes) {
		for (long seed = 1; seed < 10_000; seed++) {
			if (new SplittableRandom(seed).nextInt(count) == starterIndex) {
				return withDeck(count, seed, topFirstCodes);
			}
		}
		throw new IllegalStateException("no seed found");
	}

	/** Applies a command and, if that opened a stack window, closes it with nobody stacking. */
	public static List<GameEvent> applyAndClose(GameEngine engine, Game game, Command command) {
		List<GameEvent> events = new ArrayList<>(engine.apply(game, command));
		if (game.phase() == Phase.STACK_WINDOW) {
			events.addAll(engine.closeStackWindow(game, game.stackWindow().id()));
		}
		return events;
	}

	/** An engine whose shuffles are repeatable. */
	public static GameEngine engine(long seed) {
		return new GameEngine(new SplittableRandom(seed));
	}
}
