package com.cambio.common.exception;

/** The room already has the maximum of 8 players (R-SETUP-02). */
public class RoomFullException extends CambioException {

	public RoomFullException() {
		super(ErrorCode.ROOM_FULL, "This room is full");
	}
}
