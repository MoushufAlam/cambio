package com.cambio.game.engine;

/**
 * Something a player asks to do. The player id is trusted here: the service layer sets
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

	/** R-POWER-03: Queen. Look at one of your own occupied slots. */
	record UseQueen(String playerId, int slot) implements Command {
	}

	/** R-POWER-04: Jack. Look at one occupied slot of an opponent. */
	record UseJack(String playerId, String targetPlayerId, int slot) implements Command {
	}

	/** R-POWER-01: Ace, first part. Look at one occupied slot of an opponent. */
	record UseAce(String playerId, String targetPlayerId, int slot) implements Command {
	}

	/** R-POWER-01: Ace, second part. Swap the slot you just looked at with one of your own occupied slots. */
	record AceSwap(String playerId, int ownSlot) implements Command {
	}

	/** R-POWER-02: King. Blind swap one of your occupied slots with an opponent's occupied slot. */
	record UseKing(String playerId, int ownSlot, String targetPlayerId, int targetSlot) implements Command {
	}

	/** R-POWER-01 to R-POWER-04: give up the power (for an Ace after viewing: do not swap). */
	record SkipPower(String playerId) implements Command {
	}

	/** R-TURN-10: pass the turn without doing anything, or put a card taken from the discard pile back and pass (D-072). */
	record PassTurn(String playerId) implements Command {
	}

	/** R-CAMBIO-01: end the round now, at the start of your turn instead of taking a card. */
	record CallCambio(String playerId) implements Command {
	}

	/**
	 * R-STACK-02: try to throw your own card from this slot into the given stack window. There is no
	 * way to name another player's card (R-STACK-03).
	 */
	record Stack(String playerId, int slot, long windowId) implements Command {
	}
}
