package com.cambio.game.engine;

/**
 * One position in a hand. R-TURN-07: the index never changes; a stacked card leaves the slot
 * empty, it is never removed or renumbered.
 */
public final class Slot {

	private final int index;
	private CardInstance card;

	Slot(int index, CardInstance card) {
		this.index = index;
		this.card = card;
	}

	/** Slot number, starting at 1, fixed for the whole round. */
	public int index() {
		return index;
	}

	public boolean isOccupied() {
		return card != null;
	}

	/** The card in this slot, or null when the slot is empty. */
	public CardInstance card() {
		return card;
	}

	void place(CardInstance newCard) {
		this.card = newCard;
	}

	/** R-TURN-07: the slot stays, only its card goes. */
	void clear() {
		this.card = null;
	}
}
