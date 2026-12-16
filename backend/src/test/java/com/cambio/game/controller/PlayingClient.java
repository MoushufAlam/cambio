package com.cambio.game.controller;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.cambio.config.PlayerPrincipal;
import com.cambio.room.dto.RoomAccessResponse;
import com.jayway.jsonpath.JsonPath;

/** Test helper: a player on a real socket who keeps every frame the server ever sent them. */
final class PlayingClient extends StompSessionHandlerAdapter {

	final RoomAccessResponse who;
	final List<String> frames = new CopyOnWriteArrayList<>();
	final BlockingQueue<String> errors = new LinkedBlockingQueue<>();
	private final CompletableFuture<Void> listening = new CompletableFuture<>();
	private final StompSession session;
	private volatile String latestView;

	PlayingClient(int port, RoomAccessResponse who, SimpMessagingTemplate server) throws Exception {
		this.who = who;
		StompHeaders connect = new StompHeaders();
		connect.add("room", who.code());
		connect.add("token", who.token());
		session = new WebSocketStompClient(new StandardWebSocketClient())
				.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), connect, this).get(5, TimeUnit.SECONDS);
		subscribe("/topic/room/" + who.code() + "/events");
		subscribe("/user/queue/errors");
		subscribe("/user/queue/view");
		String user = new PlayerPrincipal(who.code(), who.playerId()).getName();
		eventually("subscribed", () -> {
			server.convertAndSendToUser(user, "/queue/view", "probe");
			return listening.isDone();
		});
	}

	void subscribe(String destination) {
		session.subscribe(destination, this);
	}

	void sendRaw(String json) {
		session.send("/app/room/" + who.code() + "/command", json.getBytes(StandardCharsets.UTF_8));
	}

	/** payload is a JSON object or null. */
	void send(String type, String payload) {
		sendRaw("{\"commandId\":\"" + UUID.randomUUID() + "\",\"type\":\"" + type + "\",\"payload\":" + payload + "}");
	}

	String nextErrorCode() throws Exception {
		String error = errors.poll(5, TimeUnit.SECONDS);
		return error == null ? "no error arrived" : JsonPath.read(error, "$.code");
	}

	long viewVersion() {
		String view = latestView;
		return view == null ? -1 : ((Number) JsonPath.read(view, "$.view.version")).longValue();
	}

	<V> V view(String path) {
		return JsonPath.read(latestView, path);
	}

	void close() {
		// B-0005: the server can close the socket between the check and the disconnect.
		try {
			if (session.isConnected()) {
				session.disconnect();
			}
		} catch (org.springframework.messaging.MessageDeliveryException alreadyClosedByTheServer) {
			// nothing left to close
		}
	}

	@Override
	public Type getPayloadType(StompHeaders headers) {
		return byte[].class;
	}

	@Override
	public void handleFrame(StompHeaders headers, Object payload) {
		String text = payload == null ? "" : new String((byte[]) payload, StandardCharsets.UTF_8);
		if (text.contains("probe")) {
			listening.complete(null);
			return;
		}
		frames.add(text);
		if (text.contains("\"commandId\"")) {
			errors.add(text);
		} else if (text.startsWith("{\"view\"")) {
			latestView = text;
		}
	}

	/** Waits for something another thread does, without a fixed sleep. */
	static void eventually(String what, BooleanSupplier condition) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (!condition.getAsBoolean()) {
			if (System.nanoTime() > deadline) {
				throw new AssertionError("timed out waiting: " + what);
			}
			java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
		}
	}

	static String payload(Map<String, Object> fields) {
		StringBuilder json = new StringBuilder("{");
		fields.forEach((k, v) -> json.append(json.length() > 1 ? "," : "").append('"').append(k).append("\":")
				.append(v instanceof String ? "\"" + v + "\"" : v));
		return json.append("}").toString();
	}
}
