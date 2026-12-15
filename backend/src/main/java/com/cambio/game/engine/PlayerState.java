package com.cambio.game.engine;

/** One player at the table: who they are and the cards they hold. */
public final class PlayerState {

	private final String playerId;
	private final Hand hand = new Hand();

	PlayerState(String playerId) {
		this.playerId = playerId;
	}

	public String playerId() {
		return playerId;
	}

	public Hand hand() {
		return hand;
	}
}
