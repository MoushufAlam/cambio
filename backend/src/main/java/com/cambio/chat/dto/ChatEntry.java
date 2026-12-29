package com.cambio.chat.dto;

/**
 * One thing a player said, as everyone in the room gets it: a text (plain, never markup, R-CHAT-04) or an
 * emote. The id grows within a room, so a browser can drop what it already has.
 */
public record ChatEntry(long id, String playerId, String name, String text, ChatRequest.Emote emote, long atEpochMs) {
}
