package com.cambio.game.dto;

import java.util.List;

/** What just happened in the game, for everyone in the room. Never holds a hidden card. */
public record GameEventsMessage(String type, long version, List<EventView> events) {

	public GameEventsMessage(long version, List<EventView> events) {
		this("GAME_EVENTS", version, events);
	}
}
