package com.cambio.common.exception;

/** Base of every named error the services throw on purpose. The message is safe to show to the player. */
public abstract class CambioException extends RuntimeException {

	private final ErrorCode code;

	protected CambioException(ErrorCode code, String message) {
		super(message);
		this.code = code;
	}

	public ErrorCode code() {
		return code;
	}
}
