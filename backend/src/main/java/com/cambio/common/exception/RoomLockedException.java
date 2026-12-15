package com.cambio.common.exception;

/** The host locked the room, so nobody new can join (R-ROOM-10). */
public class RoomLockedException extends CambioException {

	public RoomLockedException() {
		super(ErrorCode.ROOM_LOCKED, "The host has locked this room");
	}
}
