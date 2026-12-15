package com.cambio.game.engine;

import java.util.Objects;

/**
 * One physical card in one game. The id is random per game and says nothing about the card or its
 * position in the deck (R-SEC-04), so it is safe to send to every player.
 */
public record CardInstance(String id, Card card) {

	public CardInstance {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(card, "card");
	}

	/** H2: the default record text would print the card; logs must only ever show the id. */
	@Override
	public String toString() {
		return "CardInstance[" + id + "]";
	}
}
