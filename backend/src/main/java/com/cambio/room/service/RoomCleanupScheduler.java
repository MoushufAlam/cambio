package com.cambio.room.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Once a minute, asks the service to remove rooms nobody came back to (R-ROOM-06). */
@Component
public class RoomCleanupScheduler {

	private final RoomService roomService;

	public RoomCleanupScheduler(RoomService roomService) {
		this.roomService = roomService;
	}

	@Scheduled(fixedDelay = 60_000)
	void removeAbandonedRooms() {
		roomService.removeAbandonedRooms();
	}
}
