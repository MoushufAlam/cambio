package com.cambio.game.engine;

import java.util.Locale;

/** Test and simulator helper: a card in plain words, such as "7 of hearts" or "Queen of spades". */
final class CardText {

	private CardText() {
	}

	static String of(Card card) {
		return rank(card.rank()) + " of " + card.suit().name().toLowerCase(Locale.ROOT);
	}

	static String of(CardInstance instance) {
		return instance == null ? "nothing" : of(instance.card());
	}

	private static String rank(Rank rank) {
		return switch (rank) {
			case ACE -> "Ace";
			case JACK -> "Jack";
			case QUEEN -> "Queen";
			case KING -> "King";
			default -> String.valueOf(CardValue.of(rank));
		};
	}
}
