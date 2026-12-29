package com.cambio.chat.service;

import com.cambio.common.exception.CambioException;
import com.cambio.common.exception.ErrorCode;

/** The message was not sent. */
public class ChatRejectedException extends CambioException {

	private final String commandId;

	public ChatRejectedException(String commandId, ErrorCode code) {
		super(code, "chat message refused");
		this.commandId = commandId;
	}

	public String commandId() {
		return commandId;
	}
}
