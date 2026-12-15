package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Fisher-Yates shuffle driven by an injected random source, so the same seed always gives the same
 * order (R-DECK-04). The engine never creates its own randomness.
 */
public final class DeckShuffler {

	private final RandomGenerator random;

	public DeckShuffler(RandomGenerator random) {
		this.random = random;
	}

	/** Returns a new shuffled list; the input list is not changed. */
	public <T> List<T> shuffle(List<T> cards) {
		List<T> shuffled = new ArrayList<>(cards);
		for (int i = shuffled.size() - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			T swap = shuffled.get(i);
			shuffled.set(i, shuffled.get(j));
			shuffled.set(j, swap);
		}
		return shuffled;
	}
}
