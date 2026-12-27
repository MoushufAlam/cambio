package com.cambio.room.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Housekeeping: removes rooms nobody came back to (R-ROOM-06) and hands rooms over from a host who is gone (R-ROOM-05). */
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

	@Scheduled(fixedDelay = 5_000)
	void handOverAbsentHosts() {
		roomService.handOverAbsentHosts();
	}
}
