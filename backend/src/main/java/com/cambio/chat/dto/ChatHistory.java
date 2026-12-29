package com.cambio.chat.dto;

import java.util.List;

/** The last texts and emotes of a room, oldest first, for a player who has just (re)joined (R-CHAT-03). */
public record ChatHistory(List<ChatEntry> messages) {
}
