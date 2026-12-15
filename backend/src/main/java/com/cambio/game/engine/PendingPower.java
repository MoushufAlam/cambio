package com.cambio.game.engine;

/**
 * A power the current player may still use. For an Ace, once the opponent's slot has been viewed the
 * viewed target is remembered only until the player decides to swap or not; no knowledge of any
 * card is ever stored (what a player remembers is the player's job).
 *
 * @param rank           the power card's rank: ACE, JACK, QUEEN or KING
 * @param playerId       who may use it
 * @param viewedPlayerId Ace only: the opponent whose slot was just viewed, else null
 * @param viewedSlot     Ace only: that slot, else 0
 */
public record PendingPower(Rank rank, String playerId, String viewedPlayerId, int viewedSlot) {

	static PendingPower of(Rank rank, String playerId) {
		return new PendingPower(rank, playerId, null, 0);
	}

	public boolean hasViewed() {
		return viewedPlayerId != null;
	}

	PendingPower withViewed(String targetPlayerId, int slot) {
		return new PendingPower(rank, playerId, targetPlayerId, slot);
	}
}
