package com.cambio.common.exception;

/** A request value breaks a rule, such as an empty or too long name. */
public class ValidationFailedException extends CambioException {

	public ValidationFailedException(String message) {
		super(ErrorCode.VALIDATION_FAILED, message);
	}
}
