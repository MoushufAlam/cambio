package com.cambio.game.dto;

import java.util.Map;

/**
 * One player's whole picture of the game.
 *
 * @param names             seat names by player id, including players who left
 * @param waitEndsAtEpochMs when the running timer ends, or null if nothing is timed
 * @param serverTimeEpochMs the server's clock now, so a browser with a wrong clock can still count down
 * @param absentUntilEpochMs players whose connection dropped, and when the table stops waiting for them (R-ROOM-04)
 */
public record GameViewMessage(PlayerView view, Map<String, String> names, Long waitEndsAtEpochMs, long serverTimeEpochMs,
		Map<String, Long> absentUntilEpochMs) {
}
