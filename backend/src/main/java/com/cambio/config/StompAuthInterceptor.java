package com.cambio.config;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.cambio.common.exception.NotAllowedException;
import com.cambio.room.service.RoomService;

/**
 * The gate for every frame a browser sends (R-SEC-03). CONNECT must carry a valid room and token; after
 * that only an exact list of destinations is allowed. Everything else is refused, including wildcards,
 * other rooms, other players' raw queues, and sending straight to a topic to fake an event.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

	static final String ROOM_HEADER = "room";
	static final String TOKEN_HEADER = "token";

	private final RoomService rooms;

	public StompAuthInterceptor(RoomService rooms) {
		this.rooms = rooms;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor frame = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (frame == null || frame.getCommand() == null) {
			return message;   // heartbeats
		}
		switch (frame.getCommand()) {
			case CONNECT, STOMP -> connect(frame);
			case SUBSCRIBE -> require(maySubscribe(player(frame), frame.getDestination()));
			case SEND -> require(maySend(player(frame), frame.getDestination()));
			case UNSUBSCRIBE, DISCONNECT -> {
				// always fine
			}
			default -> throw new NotAllowedException();
		}
		return message;
	}

	private void connect(StompHeaderAccessor frame) {
		require(frame.getUser() == null);   // a socket keeps the identity it first proved
		String code = frame.getFirstNativeHeader(ROOM_HEADER);
		String playerId = rooms.connect(code, frame.getFirstNativeHeader(TOKEN_HEADER), frame.getSessionId());
		frame.setUser(new PlayerPrincipal(RoomService.normalizeCode(code), playerId));
	}

	@EventListener
	void onDisconnect(SessionDisconnectEvent event) {
		if (event.getUser() instanceof PlayerPrincipal player) {
			rooms.disconnect(player.roomCode(), player.playerId(), event.getSessionId());
		}
	}

	private static boolean maySubscribe(PlayerPrincipal player, String destination) {
		return ("/topic/room/" + player.roomCode() + "/events").equals(destination)
				|| ("/app/room/" + player.roomCode() + "/view").equals(destination)
				|| "/user/queue/view".equals(destination)
				|| "/user/queue/errors".equals(destination)
				|| ("/topic/room/" + player.roomCode() + "/chat").equals(destination)
				|| ("/app/room/" + player.roomCode() + "/chat").equals(destination)
				|| "/user/queue/chat-errors".equals(destination);
	}

	private static boolean maySend(PlayerPrincipal player, String destination) {
		return ("/app/room/" + player.roomCode() + "/command").equals(destination)
				|| ("/app/room/" + player.roomCode() + "/chat").equals(destination);
	}

	private static PlayerPrincipal player(StompHeaderAccessor frame) {
		if (frame.getUser() instanceof PlayerPrincipal player) {
			return player;
		}
		throw new NotAllowedException();
	}

	private static void require(boolean allowed) {
		if (!allowed) {
			throw new NotAllowedException();
		}
	}
}
