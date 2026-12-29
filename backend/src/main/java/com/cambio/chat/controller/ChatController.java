package com.cambio.chat.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import com.cambio.chat.dto.ChatEntry;
import com.cambio.chat.dto.ChatError;
import com.cambio.chat.dto.ChatHistory;
import com.cambio.chat.dto.ChatRequest;
import com.cambio.chat.service.ChatRejectedException;
import com.cambio.chat.service.ChatService;
import com.cambio.common.exception.ErrorCode;
import com.cambio.config.PlayerPrincipal;

import jakarta.validation.Valid;

/** Socket entry point for chat. The room and player always come from the socket's proven identity. */
@Controller
class ChatController {

	private static final Logger log = LoggerFactory.getLogger(ChatController.class);
	private static final String ERRORS = "/queue/chat-errors";

	private final ChatService chat;

	ChatController(ChatService chat) {
		this.chat = chat;
	}

	@MessageMapping("/room/{code}/chat")
	@SendTo("/topic/room/{code}/chat")
	ChatEntry say(PlayerPrincipal player, @Valid @Payload ChatRequest request) {
		return chat.post(player.roomCode(), player.playerId(), request);
	}

	@SubscribeMapping("/room/{code}/chat")
	ChatHistory history(PlayerPrincipal player) {
		return chat.history(player.roomCode());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	ChatError refused(ChatRejectedException refused) {
		return new ChatError(refused.commandId(), refused.code().name());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	ChatError invalid(MethodArgumentNotValidException invalid) {
		return new ChatError(null, ErrorCode.VALIDATION_FAILED.name());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	ChatError unreadable(MessageConversionException unreadable) {
		return new ChatError(null, ErrorCode.BAD_REQUEST.name());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	ChatError unexpected(Exception unexpected) {
		log.error("Unexpected error in chat", unexpected);
		return new ChatError(null, ErrorCode.INTERNAL_ERROR.name());
	}
}
