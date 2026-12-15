package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A player's cards as a list of slots with stable numbers (R-TURN-07). */
public final class Hand {

	private final List<Slot> slots = new ArrayList<>();

	/** Adds a card as a new slot at the end; the new slot gets the next number. */
	Slot append(CardInstance card) {
		Slot slot = new Slot(slots.size() + 1, card);
		slots.add(slot);
		return slot;
	}

	/** R-STACK-04: true once every slot has been stacked away. */
	public boolean isEmpty() {
		return slots.stream().noneMatch(Slot::isOccupied);
	}

	public List<Slot> slots() {
		return Collections.unmodifiableList(slots);
	}

	/** R-TURN-08: the occupied slot with the given number, or a refusal if it does not exist or is empty. */
	Slot requireOccupied(int index) {
		if (index < 1 || index > slots.size()) {
			throw new IllegalCommandException(IllegalCommandException.Reason.NO_SUCH_SLOT);
		}
		Slot slot = slots.get(index - 1);
		if (!slot.isOccupied()) {
			throw new IllegalCommandException(IllegalCommandException.Reason.SLOT_EMPTY);
		}
		return slot;
	}

	/** The slot with the given number (starting at 1). */
	public Slot slot(int index) {
		if (index < 1 || index > slots.size()) {
			throw new IllegalArgumentException("No slot " + index);
		}
		return slots.get(index - 1);
	}
}
