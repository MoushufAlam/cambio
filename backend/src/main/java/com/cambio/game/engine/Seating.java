package com.cambio.game.engine;

/** How players are placed around the table (R-SETUP-07). Seat order decides who plays after whom (R-SETUP-06). */
public enum Seating {
	/** Seats follow the order in which players joined the room. */
	JOIN_ORDER,
	/** Seats are shuffled once, when the game starts. */
	RANDOM_START,
	/** Seats are shuffled again before every new round. */
	RANDOM_EACH_ROUND
}
