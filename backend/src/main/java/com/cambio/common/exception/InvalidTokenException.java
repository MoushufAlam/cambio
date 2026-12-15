package com.cambio.common.exception;

/** The player token is missing or does not belong to this room (R-SEC-03). */
public class InvalidTokenException extends CambioException {

	public InvalidTokenException() {
		super(ErrorCode.INVALID_TOKEN, "A valid player token is required");
	}
}
