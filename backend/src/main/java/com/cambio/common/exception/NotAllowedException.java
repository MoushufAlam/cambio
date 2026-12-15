package com.cambio.common.exception;

/** The socket client tried to listen or send somewhere it may not (R-SEC-03). */
public class NotAllowedException extends CambioException {

	public NotAllowedException() {
		super(ErrorCode.NOT_ALLOWED, "You cannot do that here");
	}
}
