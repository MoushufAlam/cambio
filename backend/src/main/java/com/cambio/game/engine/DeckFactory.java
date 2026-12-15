package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Builds the standard deck: 52 cards, no jokers (R-SETUP-01). */
public final class DeckFactory {

	private DeckFactory() {
	}

	/** The 52 distinct cards in a fixed order (suit by suit, Ace to King). */
	public static List<Card> standard() {
		List<Card> cards = new ArrayList<>(52);
		for (Suit suit : Suit.values()) {
			for (Rank rank : Rank.values()) {
				cards.add(new Card(rank, suit));
			}
		}
		return cards;
	}

	/**
	 * The standard deck as card instances in the fixed order, each with a random unique id
	 * (R-SEC-04). Shuffle the result with {@link DeckShuffler}.
	 */
	public static List<CardInstance> newGameDeck(RandomGenerator random) {
		Set<String> usedIds = new HashSet<>();
		List<CardInstance> instances = new ArrayList<>(52);
		for (Card card : standard()) {
			instances.add(new CardInstance(uniqueId(random, usedIds), card));
		}
		return instances;
	}

	private static String uniqueId(RandomGenerator random, Set<String> usedIds) {
		String id;
		do {
			id = String.format("%016x", random.nextLong());
		} while (!usedIds.add(id));
		return id;
	}
}
