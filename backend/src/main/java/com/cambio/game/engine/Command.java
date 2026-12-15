package com.cambio.game.engine;

/**
 * Something a player asks to do on their turn. The player id is trusted here: the service layer sets
 * it from the player's token and never from anything the browser types (R-SEC-03).
 */
public sealed interface Command {

	String playerId();

	/** R-TURN-02: take the top card of the draw pile (only the taker sees it). */
	record DrawFromDeck(String playerId) implements Command {
	}

	/** R-TURN-02: take the top card of the discard pile. It must then be swapped in (R-TURN-04). */
	record TakeDiscard(String playerId) implements Command {
	}

	/** R-TURN-03, R-TURN-04: put the held card into one of your occupied slots; the old card goes face up on the discard pile. */
	record SwapDrawn(String playerId, int slot) implements Command {
	}

	/** R-TURN-03: throw the card drawn from the draw pile straight onto the discard pile. */
	record DiscardDrawn(String playerId) implements Command {
	}
}
