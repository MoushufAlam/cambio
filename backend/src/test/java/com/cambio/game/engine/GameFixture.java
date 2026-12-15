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
}
