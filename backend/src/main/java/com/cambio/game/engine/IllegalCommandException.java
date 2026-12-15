package com.cambio.game.engine;

/** A command was refused. The game state is exactly as it was before the command. */
public class IllegalCommandException extends RuntimeException {

	/** Stable reason codes; the service layer sends these to the player as error codes. */
	public enum Reason {
		NOT_A_PLAYER,
		WRONG_PHASE,
		NOT_YOUR_TURN,
		NO_SUCH_SLOT,
		SLOT_EMPTY,
		DECK_EMPTY,
		CANNOT_THROW_TAKEN_DISCARD,
		/** The command is for a different power than the one waiting, or comes at the wrong point of it. */
		WRONG_POWER,
		/** The target player does not exist or is yourself. */
		INVALID_TARGET,
		/** R-STACK-07: the stack window is closed or an older one was meant; no penalty. */
		STALE_WINDOW,
		/** R-CAMBIO-02: not enough full circles have been played yet. */
		CAMBIO_TOO_EARLY
	}

	private final Reason reason;

	public IllegalCommandException(Reason reason) {
		super(reason.name());
		this.reason = reason;
	}

	public Reason reason() {
		return reason;
	}
}
