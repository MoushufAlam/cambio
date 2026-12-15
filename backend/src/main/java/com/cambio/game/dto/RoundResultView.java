package com.cambio.game.dto;

import java.util.List;

/** A scored round. By rule (R-CAMBIO-04) this is the only place where all hands are shown. */
public record RoundResultView(int roundNumber, String callerId, String cause, boolean callerCorrect,
		List<PlayerResultView> players) {

	public record RevealedSlotView(int slot, CardView card) {
	}

	public record PlayerResultView(String playerId, boolean left, List<RevealedSlotView> slots, int total, int adjustment,
			int roundScore, int cumulativeScore) {
	}
}
