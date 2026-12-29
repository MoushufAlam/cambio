package com.cambio.game.engine;

/**
 * The host's rule settings for one game, with the defaults from RULES.md. Invalid values are refused
 * when the settings are created, so the engine only ever sees valid settings.
 *
 * @param rounds                    R-SETUP-05: number of rounds the host chose
 * @param minCircles                R-CAMBIO-02: full circles before Cambio may be called (1 or 2)
 * @param peekSeconds               R-PEEK-02: start-of-round peek window (3 to 15)
 * @param stackSeconds              R-STACK-07: stack window (3 to 10)
 * @param powerSeconds              R-POWER-05: time to use a power (5 to 30)
 * @param turnSeconds               R-TURN-09: turn timer, 0 = off
 * @param wrongCambioPenalty        R-SCORE-03: points added to a wrong caller
 * @param correctCambioOthersBonus  R-SCORE-04: points added to every other player after a correct call
 * @param undealtPenaltyPoints      R-PEN-02: points per penalty card that could not be dealt
 * @param seating                   R-SETUP-07: how players are placed around the table
 * @param reconnectSeconds          R-ROOM-04: how long the table waits for a player whose connection dropped (30 to 600)
 * @param viewSeconds               R-POWER-10: how long a card seen through a power stays visible (3 to 20)
 * @param lookSeconds               R-STACK-08: how long the table waits after a Jack (3 to 20)
 * @param flashSeconds              R-PEN-04: how long a wrongly stacked card is shown (2 to 10)
 */
public record GameSettings(
		int rounds,
		int minCircles,
		int peekSeconds,
		int stackSeconds,
		int powerSeconds,
		int turnSeconds,
		int wrongCambioPenalty,
		int correctCambioOthersBonus,
		int undealtPenaltyPoints,
		Seating seating,
		int reconnectSeconds,
		int viewSeconds,
		int lookSeconds,
		int flashSeconds) {

	public GameSettings {
		require(rounds >= 1, "rounds must be at least 1");
		require(minCircles >= 1 && minCircles <= 2, "minCircles must be 1 or 2");
		require(peekSeconds >= 3 && peekSeconds <= 15, "peekSeconds must be 3 to 15");
		require(stackSeconds >= 3 && stackSeconds <= 10, "stackSeconds must be 3 to 10");
		require(powerSeconds >= 5 && powerSeconds <= 30, "powerSeconds must be 5 to 30");
		require(turnSeconds >= 0, "turnSeconds must be 0 (off) or more");
		require(wrongCambioPenalty >= 0, "wrongCambioPenalty must not be negative");
		require(correctCambioOthersBonus >= 0, "correctCambioOthersBonus must not be negative");
		require(undealtPenaltyPoints >= 0, "undealtPenaltyPoints must not be negative");
		require(seating != null, "seating is required");
		require(reconnectSeconds >= 30 && reconnectSeconds <= 600, "reconnectSeconds must be 30 to 600");
		require(viewSeconds >= 3 && viewSeconds <= 20, "viewSeconds must be 3 to 20");
		require(lookSeconds >= 3 && lookSeconds <= 20, "lookSeconds must be 3 to 20");
		require(flashSeconds >= 2 && flashSeconds <= 10, "flashSeconds must be 2 to 10");
	}

	/** The same settings with the default card viewing times. */
	public GameSettings(int rounds, int minCircles, int peekSeconds, int stackSeconds, int powerSeconds, int turnSeconds,
			int wrongCambioPenalty, int correctCambioOthersBonus, int undealtPenaltyPoints, Seating seating, int reconnectSeconds) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, seating, reconnectSeconds, 10, 5, 3);
	}

	/** The same settings with the seats in the join order, as most rule tests need an exact table. */
	public GameSettings(int rounds, int minCircles, int peekSeconds, int stackSeconds, int powerSeconds, int turnSeconds,
			int wrongCambioPenalty, int correctCambioOthersBonus, int undealtPenaltyPoints) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, Seating.JOIN_ORDER);
	}

	/** The same settings with the default time (60 seconds) to come back after a disconnect. */
	public GameSettings(int rounds, int minCircles, int peekSeconds, int stackSeconds, int powerSeconds, int turnSeconds,
			int wrongCambioPenalty, int correctCambioOthersBonus, int undealtPenaltyPoints, Seating seating) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, seating, 60);
	}

	/** The defaults from RULES.md for a game of the given number of rounds. A room asks for random seating itself. */
	public static GameSettings defaults(int rounds) {
		return new GameSettings(rounds, 1, 8, 5, 12, 60, 20, 10, 50, Seating.JOIN_ORDER, 60);
	}

	public GameSettings withSeating(Seating newSeating) {
		return new GameSettings(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, newSeating, reconnectSeconds, viewSeconds, lookSeconds, flashSeconds);
	}

	private static void require(boolean ok, String message) {
		if (!ok) {
			throw new InvalidGameSetupException(message);
		}
	}
}
