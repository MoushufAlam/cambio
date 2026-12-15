package com.cambio.game.engine;

/** One player at the table: who they are, the cards they hold and whether they keep missing turns. */
public final class PlayerState {

	private final String playerId;
	private Hand hand = new Hand();
	private int cumulativeScore;
	private int consecutiveSkips;
	private boolean away;
	private boolean left;
	private int penaltyPoints;

	PlayerState(String playerId) {
		this.playerId = playerId;
	}

	public String playerId() {
		return playerId;
	}

	public Hand hand() {
		return hand;
	}

	public int consecutiveSkips() {
		return consecutiveSkips;
	}

	/** R-TURN-09: marked away after three skipped turns in a row; their turns are then skipped automatically. */
	public boolean isAway() {
		return away;
	}

	/** R-ROOM-08: left the game for good; the seat stays in the list but is never played. */
	public boolean hasLeft() {
		return left;
	}

	/** R-PEN-02: points this round for penalty cards that could not be dealt. */
	public int penaltyPoints() {
		return penaltyPoints;
	}

	void addPenaltyPoints(int points) {
		penaltyPoints += points;
	}

	void markLeft() {
		left = true;
		away = false;
	}

	/** R-SCORE-05: total of all finished rounds. */
	public int cumulativeScore() {
		return cumulativeScore;
	}

	void addToCumulative(int roundScore) {
		cumulativeScore += roundScore;
	}

	/** A new round: fresh empty hand (slots start again at 1), no penalty points, no skips. Away and left stay. */
	void resetForNewRound() {
		hand = new Hand();
		penaltyPoints = 0;
		consecutiveSkips = 0;
	}

	void recordSkip() {
		consecutiveSkips++;
	}

	void markAway() {
		away = true;
	}

	/** The player acted or came back: skips and away status are cleared. */
	void markActive() {
		consecutiveSkips = 0;
		away = false;
	}
}
