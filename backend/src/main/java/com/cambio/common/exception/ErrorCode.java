package com.cambio.common.exception;

/** Stable error codes. Clients may rely on these strings; never rename one. */
public enum ErrorCode {
	VALIDATION_FAILED,
	BAD_REQUEST,
	INVALID_SETTINGS,
	INVALID_TOKEN,
	NOT_HOST,
	NOT_ALLOWED,
	ROOM_NOT_FOUND,
	ROOM_FULL,
	NAME_TAKEN,
	GAME_ALREADY_STARTED,
	ROOM_LOCKED,
	SETTINGS_LOCKED,
	NO_GAME,
	NOT_ENOUGH_PLAYERS,
	RATE_LIMITED,
	INTERNAL_ERROR
}
