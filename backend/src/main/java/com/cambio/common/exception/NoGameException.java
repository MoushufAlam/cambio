package com.cambio.common.exception;

/** A game command arrived but the room has no game. */
public class NoGameException extends CambioException {

	public NoGameException() {
		super(ErrorCode.NO_GAME, "No game is running in this room");
	}
}
