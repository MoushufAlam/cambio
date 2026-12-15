package com.cambio.common.exception;

/** Another player in the room already uses this name. */
public class NameTakenException extends CambioException {

	public NameTakenException() {
		super(ErrorCode.NAME_TAKEN, "That name is already taken in this room");
	}
}
