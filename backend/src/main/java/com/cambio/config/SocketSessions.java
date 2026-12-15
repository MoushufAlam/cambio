package com.cambio.config;

import java.io.IOException;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;

/** Keeps the open sockets so the server can close one, for example when its player leaves the room. */
@Component
public class SocketSessions {

	private static final Logger log = LoggerFactory.getLogger(SocketSessions.class);

	private final ConcurrentHashMap<String, WebSocketSession> open = new ConcurrentHashMap<>();

	WebSocketHandler track(WebSocketHandler handler) {
		return new WebSocketHandlerDecorator(handler) {
			@Override
			public void afterConnectionEstablished(WebSocketSession session) throws Exception {
				open.put(session.getId(), session);
				super.afterConnectionEstablished(session);
			}

			@Override
			public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
				open.remove(session.getId());
				super.afterConnectionClosed(session, status);
			}
		};
	}

	/** Closes on separate threads: callers hold a room lock, and a slow network must not hold it up. */
	public void closeAll(Collection<String> sessionIds) {
		for (String id : sessionIds) {
			WebSocketSession session = open.get(id);
			if (session != null) {
				Thread.startVirtualThread(() -> close(session));
			}
		}
	}

	private static void close(WebSocketSession session) {
		try {
			session.close(CloseStatus.POLICY_VIOLATION);
		} catch (IOException e) {
			log.debug("Socket {} was already closing", session.getId());
		}
	}
}
