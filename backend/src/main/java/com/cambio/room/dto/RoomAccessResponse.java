package com.cambio.room.dto;

/** What a player gets when they create or join: their id and their secret token. The token is shown only here. */
public record RoomAccessResponse(String code, String playerId, String token) {

	/** H9: never let the token reach a log through toString. */
	@Override
	public String toString() {
		return "RoomAccessResponse[code=" + code + ", playerId=" + playerId + "]";
	}
}
