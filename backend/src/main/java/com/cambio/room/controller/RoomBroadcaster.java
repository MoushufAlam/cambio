package com.cambio.room.controller;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.cambio.config.SocketSessions;
import com.cambio.room.service.RoomChanged;

/** Sends lobby changes to the room's topic and cuts the sockets of players who left. No decisions here. */
@Component
class RoomBroadcaster {

	private final SimpMessagingTemplate messages;
	private final SocketSessions sockets;

	RoomBroadcaster(SimpMessagingTemplate messages, SocketSessions sockets) {
		this.messages = messages;
		this.sockets = sockets;
	}

	@EventListener
	void onRoomChanged(RoomChanged change) {
		sockets.closeAll(change.endedSessions());
		messages.convertAndSend("/topic/room/" + change.code() + "/events", change.event());
	}
}
