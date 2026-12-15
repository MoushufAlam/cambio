package com.cambio.room.repository;

import java.util.Collection;
import java.util.Optional;

import com.cambio.room.model.Room;

/** Storage of rooms, nothing else. The only interface kept for a later swap (Phase 5 may add a database). */
public interface RoomRepository {

	/** Stores the room unless its code is already used; true if it was stored. */
	boolean saveIfAbsent(Room room);

	Optional<Room> findByCode(String code);

	void delete(String code);

	Collection<Room> findAll();
}
