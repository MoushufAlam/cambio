package com.cambio.game.dto;

/** One line of a room's action log (CLAUDE.md section 7). Never holds a card, a token or a command id. */
public record ActionLogEntry(String ts, String room, int round, int turn, long seq, String actor, String action, Integer slot,
		String result, String note) {
}
