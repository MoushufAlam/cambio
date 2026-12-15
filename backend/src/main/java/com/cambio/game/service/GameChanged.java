package com.cambio.game.service;

import java.util.Map;

import com.cambio.game.dto.GameEventsMessage;
import com.cambio.game.dto.GameViewMessage;

/**
 * Published inside the server while the room's lock is held, so everyone receives changes in order.
 *
 * @param views each player's own picture, by player id
 */
public record GameChanged(String roomCode, GameEventsMessage events, Map<String, GameViewMessage> views) {
}
