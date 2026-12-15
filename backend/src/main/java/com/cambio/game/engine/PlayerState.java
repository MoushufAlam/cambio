package com.cambio.game.engine;

/** One player at the table: who they are, the cards they hold and whether they keep missing turns. */
public final class PlayerState {

	private final String playerId;
	private final Hand hand = new Hand();
	private int consecutiveSkips;
	private boolean away;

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
