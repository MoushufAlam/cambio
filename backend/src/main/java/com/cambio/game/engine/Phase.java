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
	AWAITING_POWER,
	/** Anyone may stack a matching card of their own until the service closes the window (R-STACK-01). */
	STACK_WINDOW,
	/** R-CAMBIO-06: a hand was emptied, so the round is over and waits to be scored (step 1.7). */
	ROUND_OVER,
	/** R-ROOM-08: fewer than two players are left, so nobody can play on. */
	GAME_OVER
}
