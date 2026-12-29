package com.cambio.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.chat.dto.ChatEntry;
import com.cambio.chat.dto.ChatRequest;
import com.cambio.chat.service.ChatRejectedException;
import com.cambio.chat.service.ChatService;
import com.cambio.common.exception.ErrorCode;
import com.cambio.game.engine.MutableClock;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.repository.InMemoryRoomRepository;
import com.cambio.room.service.PlayerTokenService;
import com.cambio.room.service.RoomChanged;
import com.cambio.room.service.RoomCodeGenerator;
import com.cambio.room.service.RoomService;

class ChatServiceTest {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-30T10:00:00Z"));
	private ChatService chat;
	private RoomAccessResponse asha;
	private int count;

	@BeforeEach
	void aRoom() {
		SecureRandom random = new SecureRandom();
		RoomService rooms = new RoomService(new InMemoryRoomRepository(), new RoomCodeGenerator(random),
				new PlayerTokenService(random), clock, random, event -> {
					if (chat != null) {
						chat.onRoomChanged((RoomChanged) event);
					}
				});
		chat = new ChatService(rooms, clock);
		asha = rooms.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(1, null, null, null, null, null, null, null, null)));
		// The room announces its players when one connects.
		rooms.connect(asha.code(), asha.token(), "s-asha");
	}

	private ChatEntry say(String text) {
		return chat.post(asha.code(), asha.playerId(), new ChatRequest("c" + (++count), text, null));
	}

	private void assertRefused(ChatRequest request, String playerId, ErrorCode code) {
		assertThatThrownBy(() -> chat.post(asha.code(), playerId, request))
				.isInstanceOfSatisfying(ChatRejectedException.class, e -> assertThat(e.code()).isEqualTo(code));
	}

	@Test
	@DisplayName("R-CHAT-01 a text and an emote carry the speaker's name")
	void r_chat_01_textAndEmote() {
		assertThat(say("  hello  ")).satisfies(e -> {
			assertThat(e.name()).isEqualTo("Asha");
			assertThat(e.text()).isEqualTo("hello");
		});
		ChatEntry emote = chat.post(asha.code(), asha.playerId(), new ChatRequest("e", null, ChatRequest.Emote.FIRE));
		assertThat(emote.emote()).isEqualTo(ChatRequest.Emote.FIRE);
		assertThat(chat.history(asha.code()).messages()).extracting(ChatEntry::text, ChatEntry::emote)
				.containsExactly(tuple("hello", null), tuple(null, ChatRequest.Emote.FIRE));
	}

	@Test
	@DisplayName("R-CHAT-02 200 characters are accepted and 201 refused; an emoji counts as one")
	void r_chat_02_length() {
		assertThat(say("a".repeat(199) + "😀").text()).endsWith("😀");
		assertRefused(new ChatRequest("x", "a".repeat(201), null), asha.playerId(), ErrorCode.VALIDATION_FAILED);
	}

	@Test
	@DisplayName("R-CHAT-02 empty messages are refused, and so is a text together with an emote, or neither")
	void r_chat_02_emptyOrMixed() {
		for (ChatRequest bad : new ChatRequest[] { new ChatRequest("1", "   \n\t ", null),
				new ChatRequest("2", "hi", ChatRequest.Emote.WOW), new ChatRequest("3", null, null) }) {
			assertRefused(bad, asha.playerId(), ErrorCode.VALIDATION_FAILED);
		}
	}

	@Test
	@DisplayName("R-CHAT-02 control characters and right-to-left overrides are removed, markup is kept as typed (R-CHAT-04)")
	void r_chat_02_cleaning() {
		assertThat(say("a\u0000b\u0007\nc\u202Ed").text()).isEqualTo("ab cd");
		assertThat(say("<b>bold</b>").text()).isEqualTo("<b>bold</b>");
	}

	@Test
	@DisplayName("R-CHAT-02 the sixth message within 5 seconds is refused, and speaking works again after")
	void r_chat_02_rateLimit() {
		for (int i = 0; i < 5; i++) {
			say("m" + i);
		}
		assertRefused(new ChatRequest("six", "too fast", null), asha.playerId(), ErrorCode.RATE_LIMITED);
		assertRefused(new ChatRequest("seven", null, ChatRequest.Emote.CRY), asha.playerId(), ErrorCode.RATE_LIMITED);
		clock.advance(Duration.ofSeconds(5));
		assertThat(say("again").text()).isEqualTo("again");
	}

	@Test
	@DisplayName("R-CHAT-03 only the last 100 messages are kept, oldest first")
	void r_chat_03_history() {
		for (int i = 1; i <= 103; i++) {
			say("m" + i);
			clock.advance(Duration.ofSeconds(2));
		}
		assertThat(chat.history(asha.code()).messages()).hasSize(100).extracting(ChatEntry::text).startsWith("m4").endsWith("m103");
	}

	@Test
	@DisplayName("R-SEC-03 someone who is not in the room cannot speak in it")
	void r_sec_03_stranger() {
		assertRefused(new ChatRequest("x", "hi", null), "p_nobody", ErrorCode.NOT_ALLOWED);
	}
}
