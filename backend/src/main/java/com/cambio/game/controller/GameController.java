package com.cambio.game.controller;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import com.cambio.common.exception.ErrorCode;
import com.cambio.config.PlayerPrincipal;
import com.cambio.game.dto.CommandError;
import com.cambio.game.dto.CommandRequest;
import com.cambio.game.dto.GameViewMessage;
import com.cambio.game.service.CommandRejectedException;
import com.cambio.game.service.GameService;

import jakarta.validation.Valid;

/** Socket entry point for playing. The room and player always come from the socket's proven identity (R-SEC-03). */
@Controller
class GameController {

	private static final Logger log = LoggerFactory.getLogger(GameController.class);
	private static final String ERRORS = "/queue/errors";

	private final GameService games;

	GameController(GameService games) {
		this.games = games;
	}

	@MessageMapping("/room/{code}/command")
	void command(PlayerPrincipal player, @Valid @Payload CommandRequest request) {
		games.handle(player.roomCode(), player.playerId(), request);
	}

	/** Subscribing here answers once with the current picture, so a browser that (re)connects is up to date. */
	@SubscribeMapping("/room/{code}/view")
	GameViewMessage currentView(PlayerPrincipal player) {
		Optional<GameViewMessage> view = games.currentView(player.roomCode(), player.playerId());
		return view.orElse(null);
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	CommandError rejected(CommandRejectedException refused) {
		return new CommandError(refused.commandId(), refused.code());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	CommandError invalid(MethodArgumentNotValidException invalid) {
		return new CommandError(null, ErrorCode.VALIDATION_FAILED.name());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	CommandError unreadable(MessageConversionException unreadable) {
		return new CommandError(null, ErrorCode.BAD_REQUEST.name());
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	CommandError unexpected(Exception unexpected) {
		log.error("Unexpected error in a game command", unexpected);
		return new CommandError(null, ErrorCode.INTERNAL_ERROR.name());
	}
}
