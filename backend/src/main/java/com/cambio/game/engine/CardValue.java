package com.cambio.game.engine;

/** Scoring value of a card. R-SCORE-01: Ace 1, 2 to 10 face value, Jack, Queen and King 10. */
public final class CardValue {

	private CardValue() {
	}

	public static int of(Rank rank) {
		return switch (rank) {
			case ACE -> 1;
			case TWO -> 2;
			case THREE -> 3;
			case FOUR -> 4;
			case FIVE -> 5;
			case SIX -> 6;
			case SEVEN -> 7;
			case EIGHT -> 8;
			case NINE -> 9;
			case TEN, JACK, QUEEN, KING -> 10;
		};
	}

	public static int of(Card card) {
		return of(card.rank());
	}
}
