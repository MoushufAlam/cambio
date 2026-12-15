package com.cambio.common.exception;

/** There is no room with this code. */
public class RoomNotFoundException extends CambioException {

	public RoomNotFoundException() {
		super(ErrorCode.ROOM_NOT_FOUND, "No room with that code");
	}
}
