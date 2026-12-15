package com.cambio.room.service;

import java.util.Set;

import com.cambio.room.dto.RoomEvent;

/**
 * Published inside the server while the room's lock is held, so changes are announced in order.
 *
 * @param endedSessions sockets that must be closed because their player left the room
 */
public record RoomChanged(String code, RoomEvent event, Set<String> endedSessions) {
}
