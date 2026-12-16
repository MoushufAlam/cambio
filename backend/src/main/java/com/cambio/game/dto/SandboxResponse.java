package com.cambio.game.dto;

import java.util.List;

/** Dev sandbox: the room that was made and a seat token for every player, so one page can play them all. */
public record SandboxResponse(String code, List<Seat> players) {

	public record Seat(String name, String playerId, String token) {

		/** H9: never let the token reach a log through toString. */
		@Override
		public String toString() {
			return "Seat[name=" + name + ", playerId=" + playerId + "]";
		}
	}
}
