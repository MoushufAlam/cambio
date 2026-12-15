package com.cambio.room.dto;

/** The host locks or unlocks the room (R-ROOM-10). */
public record LockRequest(boolean locked) {
}
