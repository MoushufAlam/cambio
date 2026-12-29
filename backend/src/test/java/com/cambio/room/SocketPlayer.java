package com.cambio.room;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/** Test helper: one real STOMP client, recording what it receives and how it was refused. */
final class SocketPlayer extends StompSessionHandlerAdapter {

	private static final long WAIT_SECONDS = 5;
	private static final String PROBE = "\"probe\"";

	final CompletableFuture<StompSession> connected = new CompletableFuture<>();
	final CompletableFuture<String> refusal = new CompletableFuture<>();
	final CompletableFuture<Void> closed = new CompletableFuture<>();
	private final BlockingQueue<String> received = new LinkedBlockingQueue<>();
	private final CompletableFuture<Void> listening = new CompletableFuture<>();

	static SocketPlayer open(int port, String room, String token, String origin) {
		SocketPlayer player = new SocketPlayer();
		WebSocketHttpHeaders handshake = new WebSocketHttpHeaders();
		if (origin != null) {
			handshake.setOrigin(origin);
		}
		StompHeaders connect = new StompHeaders();
		if (room != null) {
			connect.add("room", room);
		}
		if (token != null) {
			connect.add("token", token);
		}
		new WebSocketStompClient(new StandardWebSocketClient())
				.connectAsync("ws://localhost:" + port + "/ws", handshake, connect, player)
				.whenComplete((session, error) -> {
					if (error != null) {
						player.connected.completeExceptionally(error);
					}
				});
		return player;
	}

	StompSession session() throws Exception {
		return connected.get(WAIT_SECONDS, TimeUnit.SECONDS);
	}

	/** Subscribes to the room's events and returns once the server really delivers them (no sleeping). */
	SocketPlayer listen(String room, SimpMessagingTemplate server) throws Exception {
		return listenTo("/topic/room/" + room + "/events", server);
	}

	/** The same for any topic. One topic per player. */
	SocketPlayer listenTo(String topic, SimpMessagingTemplate server) throws Exception {
		session().subscribe(topic, this);
		for (int i = 0; i < 250 && !listening.isDone(); i++) {
			server.convertAndSend(topic, "probe");
			try {
				listening.get(20, TimeUnit.MILLISECONDS);
			} catch (java.util.concurrent.TimeoutException notYet) {
				// probe again
			}
		}
		listening.get(0, TimeUnit.MILLISECONDS);
		return this;
	}

	String nextEvent() throws Exception {
		String event = received.poll(WAIT_SECONDS, TimeUnit.SECONDS);
		if (event == null) {
			throw new AssertionError("no event arrived within " + WAIT_SECONDS + " s");
		}
		return event;
	}

	boolean hasNoEvents() {
		return received.isEmpty();
	}

	String refusalCode() throws Exception {
		return refusal.get(WAIT_SECONDS, TimeUnit.SECONDS);
	}

	void awaitClosed() throws Exception {
		closed.get(WAIT_SECONDS, TimeUnit.SECONDS);
	}

	@Override
	public void afterConnected(StompSession session, StompHeaders headers) {
		connected.complete(session);
	}

	@Override
	public Type getPayloadType(StompHeaders headers) {
		return byte[].class;
	}

	/** Called for ERROR frames (session handler) and for room events (subscription). */
	@Override
	public void handleFrame(StompHeaders headers, Object payload) {
		String text = payload == null ? "" : new String((byte[]) payload, StandardCharsets.UTF_8);
		if (headers.getSubscription() == null) {
			refusal.complete(text);
		} else if (text.equals(PROBE) || text.equals("probe")) {
			listening.complete(null);
		} else {
			received.add(text);
		}
	}

	@Override
	public void handleException(StompSession s, StompCommand c, StompHeaders h, byte[] p, Throwable error) {
		refusal.completeExceptionally(error);
	}

	@Override
	public void handleTransportError(StompSession session, Throwable error) {
		closed.complete(null);
	}
}
