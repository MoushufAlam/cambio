package com.cambio.game.controller;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.cambio.config.PlayerPrincipal;
import com.cambio.game.service.GameChanged;

/** Sends the public events to the room and each player's own view to that player alone. No decisions here. */
@Component
class GameBroadcaster {

	private final SimpMessagingTemplate messages;

	GameBroadcaster(SimpMessagingTemplate messages) {
		this.messages = messages;
	}

	@EventListener
	void onGameChanged(GameChanged change) {
		messages.convertAndSend("/topic/room/" + change.roomCode() + "/events", change.events());
		change.views().forEach((playerId, view) ->
				messages.convertAndSendToUser(new PlayerPrincipal(change.roomCode(), playerId).getName(), "/queue/view", view));
	}
}
