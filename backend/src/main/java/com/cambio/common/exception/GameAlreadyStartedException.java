package com.cambio.common.exception;

/** Nobody can join once the game has started (R-ROOM-04). */
public class GameAlreadyStartedException extends CambioException {

	public GameAlreadyStartedException() {
		super(ErrorCode.GAME_ALREADY_STARTED, "The game has already started");
	}
}
