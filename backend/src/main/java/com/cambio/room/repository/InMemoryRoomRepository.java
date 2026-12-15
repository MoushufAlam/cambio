package com.cambio.room.repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import com.cambio.room.model.Room;

/** Rooms in memory (D-005). A restart ends every game. */
@Repository
public class InMemoryRoomRepository implements RoomRepository {

	private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();

	@Override
	public boolean saveIfAbsent(Room room) {
		return rooms.putIfAbsent(room.code(), room) == null;
	}

	@Override
	public Optional<Room> findByCode(String code) {
		return Optional.ofNullable(rooms.get(code));
	}

	@Override
	public void delete(String code) {
		rooms.remove(code);
	}

	@Override
	public Collection<Room> findAll() {
		return new ArrayList<>(rooms.values());
	}
}
