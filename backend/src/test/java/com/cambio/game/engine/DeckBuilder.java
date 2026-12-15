package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Test helper: builds a rigged deck from codes like "AS", "4H", "10D", "KC". The first code is the top card. */
public final class DeckBuilder {

	private static final Map<String, Rank> RANKS = Map.ofEntries(
			Map.entry("A", Rank.ACE), Map.entry("2", Rank.TWO), Map.entry("3", Rank.THREE),
			Map.entry("4", Rank.FOUR), Map.entry("5", Rank.FIVE), Map.entry("6", Rank.SIX),
			Map.entry("7", Rank.SEVEN), Map.entry("8", Rank.EIGHT), Map.entry("9", Rank.NINE),
			Map.entry("10", Rank.TEN), Map.entry("J", Rank.JACK), Map.entry("Q", Rank.QUEEN),
			Map.entry("K", Rank.KING));

	private static final Map<Character, Suit> SUITS = Map.of(
			'S', Suit.SPADES, 'H', Suit.HEARTS, 'D', Suit.DIAMONDS, 'C', Suit.CLUBS);

	private DeckBuilder() {
	}

	public static Deck of(String... codes) {
		return new Deck(instances(codes));
	}

	public static List<CardInstance> instances(String... codes) {
		List<CardInstance> cards = new ArrayList<>();
		for (int i = 0; i < codes.length; i++) {
			cards.add(new CardInstance("t" + (i + 1), card(codes[i])));
		}
		return cards;
	}

	public static Card card(String code) {
		String rankPart = code.substring(0, code.length() - 1);
		Rank rank = RANKS.get(rankPart);
		Suit suit = SUITS.get(code.charAt(code.length() - 1));
		if (rank == null || suit == null) {
			throw new IllegalArgumentException("Bad card code: " + code);
		}
		return new Card(rank, suit);
	}
}
