package com.cambio.game.engine;

import com.cambio.game.engine.Command.Stack;
import com.cambio.game.engine.IllegalCommandException.Reason;

/** Judges a stack attempt against the window and the hand as they are right now (R-STACK-09). */
final class StackValidator {

	/** The slot being stacked, or a refusal without penalty if the attempt is stale or has no card. */
	Slot requireStackable(Game game, PlayerState player, Stack command) {
		StackWindow window = game.stackWindow();
		// R-STACK-07: attempts for a closed or older window cost nothing.
		if (window == null || window.id() != command.windowId()) {
			throw new IllegalCommandException(Reason.STALE_WINDOW);
		}
		// R-STACK-08: during the look time after a Jack there is nothing to stack.
		if (!window.stackable()) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
		return player.hand().requireOccupied(command.slot());
	}

	/** R-STACK-02: only the rank has to match, never the suit. */
	boolean matches(StackWindow window, Slot slot) {
		return slot.card().card().rank() == window.rank();
	}
}
