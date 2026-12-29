package com.cambio.room;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompSession;

import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.service.RoomService;
import com.jayway.jsonpath.JsonPath;

/** Chat over real STOMP connections (step 4.1). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatSocketTest {

	@LocalServerPort
	private int port;
	@Autowired
	private RoomService rooms;
	@Autowired
	private SimpMessagingTemplate server;

	private final List<SocketPlayer> opened = new ArrayList<>();

	@AfterEach
	void closeSockets() {
		for (SocketPlayer player : opened) {
			try {
				StompSession session = player.connected.getNow(null);
				if (session != null && session.isConnected()) {
					session.disconnect();
				}
			} catch (MessageDeliveryException | java.util.concurrent.CompletionException alreadyClosed) {
				// nothing left to close
			}
		}
	}

	private SocketPlayer open(RoomAccessResponse who) {
		SocketPlayer player = SocketPlayer.open(port, who.code(), who.token(), null);
		opened.add(player);
		return player;
	}

	private RoomAccessResponse create() {
		return rooms.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(1, null, null, null, null, null, null, null, null)));
	}

	private static void say(SocketPlayer player, RoomAccessResponse who, String json) throws Exception {
		var headers = new org.springframework.messaging.simp.stomp.StompHeaders();
		headers.setDestination("/app/room/" + who.code() + "/chat");
		headers.add("content-type", "application/json");
		player.session().send(headers, json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	@Test
	@DisplayName("R-CHAT-01 R-CHAT-03 R-CHAT-04 a message reaches the other player as plain text, and a rejoiner gets it")
	void r_chat_03_messageAndHistory() throws Exception {
		RoomAccessResponse asha = create();
		RoomAccessResponse ravi = rooms.joinRoom(asha.code(), new JoinRoomRequest("Ravi"));
		String topic = "/topic/room/" + asha.code() + "/chat";
		SocketPlayer listener = open(ravi).listenTo(topic, server);
		SocketPlayer speaker = open(asha);
		speaker.session();

		say(speaker, asha, "{\"commandId\":\"1\",\"text\":\"<script>x</script>\"}");

		String heard = listener.nextEvent();
		assertThat((String) JsonPath.read(heard, "$.text")).isEqualTo("<script>x</script>");
		assertThat((String) JsonPath.read(heard, "$.name")).isEqualTo("Asha");

		SocketPlayer again = open(ravi);
		again.session().subscribe("/app/room/" + asha.code() + "/chat", again);
		assertThat((List<String>) JsonPath.read(again.nextEvent(), "$.messages[*].text")).containsExactly("<script>x</script>");
	}

	@Test
	@DisplayName("R-SEC-03 a player cannot listen to another room's chat")
	void r_sec_03_otherRoom() throws Exception {
		RoomAccessResponse asha = create();
		RoomAccessResponse other = create();
		SocketPlayer player = open(asha);

		player.session().subscribe("/topic/room/" + other.code() + "/chat", player);

		assertThat(player.refusalCode()).isEqualTo("NOT_ALLOWED");
	}
}
