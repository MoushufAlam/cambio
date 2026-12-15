package com.cambio.common.exception;

/** A game needs at least 2 players (R-SETUP-02). */
public class NotEnoughPlayersException extends CambioException {

	public NotEnoughPlayersException() {
		super(ErrorCode.NOT_ENOUGH_PLAYERS, "At least 2 players are needed");
	}
}
