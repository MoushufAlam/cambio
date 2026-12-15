package com.cambio.game.engine;

import java.util.Objects;

/** One kind of playing card (rank and suit), for example the four of hearts. */
public record Card(Rank rank, Suit suit) {

	public Card {
		Objects.requireNonNull(rank, "rank");
		Objects.requireNonNull(suit, "suit");
	}
}
