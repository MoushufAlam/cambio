package com.cambio.common.exception;

/** The host's settings are outside the allowed ranges. */
public class InvalidSettingsException extends CambioException {

	public InvalidSettingsException(String message) {
		super(ErrorCode.INVALID_SETTINGS, message);
	}
}
