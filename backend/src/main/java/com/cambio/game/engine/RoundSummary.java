package com.cambio.game.engine;

import java.util.List;

/**
 * What a finished round looked like. This is the only moment all cards are shown (R-CAMBIO-04), so it
 * is built once, when the round ends, and is public.
 *
 * @param callerId      the player who called Cambio, or who emptied their hand first
 * @param callerCorrect R-CAMBIO-05: true only if the caller's total was strictly the lowest
 */
public record RoundSummary(int roundNumber, String callerId, Cause cause, boolean callerCorrect,
		List<PlayerRoundResult> players) {

	public enum Cause {
		/** R-CAMBIO-01: the player whose turn it was called Cambio. */
		CALLED,
		/** R-CAMBIO-06: a player stacked away their last card. */
		EMPTY_HAND
	}

	/** One occupied slot, shown face up. */
	public record RevealedSlot(int slot, Card card) {
	}

	/**
	 * One player's round.
	 *
	 * @param total      R-SCORE-02: sum of the card values still in the hand, penalty cards included
	 * @param adjustment R-SCORE-03, R-SCORE-04 and undealt penalty points (R-PEN-02)
	 * @param roundScore total plus adjustment
	 * @param left       the player left the game; ignored when judging the round (R-ROOM-08)
	 */
	public record PlayerRoundResult(String playerId, boolean left, List<RevealedSlot> slots, int total, int adjustment,
			int roundScore, int cumulativeScore) {
	}
}
