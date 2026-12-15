package com.cambio.common.exception;

/** Too many requests from one address. */
public class RateLimitedException extends CambioException {

	public RateLimitedException() {
		super(ErrorCode.RATE_LIMITED, "Too many requests, slow down");
	}
}
