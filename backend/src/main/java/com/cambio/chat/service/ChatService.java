package com.cambio.chat.service;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.cambio.chat.dto.ChatEntry;
import com.cambio.chat.dto.ChatHistory;
import com.cambio.chat.dto.ChatRequest;
import com.cambio.common.exception.ErrorCode;
import com.cambio.common.ratelimit.FixedWindowRateLimiter;
import com.cambio.room.service.RoomChanged;
import com.cambio.room.service.RoomService;

/**
 * Checks, limits and remembers what players say. It has its own thread-safe storage and never takes a
 * room's game lock, so a flood of chat cannot delay a move. Message texts are never logged.
 */
@Service
public class ChatService {

	/** R-CHAT-02. */
	private static final int MESSAGES_PER_WINDOW = 5;
	private static final Duration WINDOW = Duration.ofSeconds(5);
	/** R-CHAT-03. */
	private static final int REMEMBERED = 100;

	private static final class Talk {
		/** Player names as the room last announced them; read without the room's lock. */
		final Map<String, String> names = new ConcurrentHashMap<>();
		final ArrayDeque<ChatEntry> texts = new ArrayDeque<>();   // guarded by itself
		final AtomicLong lastId = new AtomicLong();
	}

	private final Map<String, Talk> rooms = new ConcurrentHashMap<>();
	private final FixedWindowRateLimiter limiter;
	private final RoomService roomService;
	private final Clock clock;

	public ChatService(RoomService roomService, Clock clock) {
		this.roomService = roomService;
		this.clock = clock;
		this.limiter = new FixedWindowRateLimiter(clock, MESSAGES_PER_WINDOW, WINDOW);
	}

	@EventListener
	public void onRoomChanged(RoomChanged change) {
		Talk talk = talk(change.code());
		change.event().room().players().forEach(p -> talk.names.put(p.playerId(), p.name()));
		talk.names.keySet().retainAll(change.event().room().players().stream().map(p -> p.playerId()).toList());
	}

	public ChatEntry post(String roomCode, String playerId, ChatRequest request) {
		Talk talk = talk(roomCode);
		String name = talk.names.get(playerId);
		if (name == null) {
			throw new ChatRejectedException(request.commandId(), ErrorCode.NOT_ALLOWED);
		}
		boolean isText = request.text() != null;
		String text = isText ? ChatText.clean(request.text()) : null;
		if (isText == (request.emote() != null) || (isText && !ChatText.fits(text))) {
			throw new ChatRejectedException(request.commandId(), ErrorCode.VALIDATION_FAILED);
		}
		// Texts and emotes share the limit, or emotes would be a way round it.
		if (!limiter.tryAcquire(roomCode + ':' + playerId)) {
			throw new ChatRejectedException(request.commandId(), ErrorCode.RATE_LIMITED);
		}
		synchronized (talk.texts) {
			ChatEntry entry = new ChatEntry(talk.lastId.incrementAndGet(), playerId, name, text, request.emote(), clock.millis());
			if (isText) {   // an emote is of the moment and is not kept
				talk.texts.addLast(entry);
				if (talk.texts.size() > REMEMBERED) {
					talk.texts.removeFirst();
				}
			}
			return entry;
		}
	}

	public ChatHistory history(String roomCode) {
		Talk talk = talk(roomCode);
		synchronized (talk.texts) {
			return new ChatHistory(List.copyOf(talk.texts));
		}
	}

	/** Forgets the talk of rooms that no longer exist. */
	@Scheduled(fixedDelay = 60_000)
	public void forgetRemovedRooms() {
		rooms.keySet().removeIf(code -> !roomService.exists(code));
	}

	private Talk talk(String roomCode) {
		return rooms.computeIfAbsent(roomCode, code -> new Talk());
	}
}
