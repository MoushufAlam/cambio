package com.cambio.game.engine;

/** Where a round is up to. More phases are added as the steps that need them are built. */
public enum Phase {
	/** R-PEEK-01: every player may look at their start cards. */
	PEEK,
	/** The current player must take a card (R-TURN-01). */
	TURN_START,
	/** The current player holds a taken card and must swap it in or throw it (R-TURN-03, R-TURN-04). */
	AWAITING_PLACEMENT,
	/** The current player threw a power card and may use or skip its power (R-TURN-06, R-POWER-01 to R-POWER-04). */
	AWAITING_POWER
}
