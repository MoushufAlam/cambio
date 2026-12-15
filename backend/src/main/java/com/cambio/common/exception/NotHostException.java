package com.cambio.common.exception;

/** Only the host may do this (R-ROOM-09). */
public class NotHostException extends CambioException {

	public NotHostException() {
		super(ErrorCode.NOT_HOST, "Only the host can do this");
	}
}
