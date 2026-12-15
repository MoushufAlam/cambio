package com.cambio.config;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

import com.cambio.common.exception.CambioException;
import com.cambio.common.exception.ErrorCode;

/** A refused frame is answered with an ERROR frame holding only a stable code; the socket then closes. */
@Component
public class StompErrorHandler extends StompSubProtocolErrorHandler {

	private static final Logger log = LoggerFactory.getLogger(StompErrorHandler.class);

	@Override
	public Message<byte[]> handleClientMessageProcessingError(Message<byte[]> clientMessage, Throwable error) {
		ErrorCode code = codeOf(error);
		if (code == ErrorCode.INTERNAL_ERROR) {
			log.error("Unexpected socket error", error);
		}
		StompHeaderAccessor frame = StompHeaderAccessor.create(StompCommand.ERROR);
		frame.setMessage(code.name());
		frame.setLeaveMutable(true);
		return MessageBuilder.createMessage(code.name().getBytes(StandardCharsets.UTF_8), frame.getMessageHeaders());
	}

	private static ErrorCode codeOf(Throwable error) {
		for (Throwable t = error; t != null; t = t.getCause()) {
			if (t instanceof CambioException known) {
				return known.code();
			}
		}
		return ErrorCode.INTERNAL_ERROR;
	}
}
