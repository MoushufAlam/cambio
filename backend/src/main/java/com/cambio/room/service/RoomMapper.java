package com.cambio.room.service;

import java.util.List;

import com.cambio.game.engine.GameSettings;
import com.cambio.game.engine.InvalidGameSetupException;
import com.cambio.game.engine.Seating;
import com.cambio.room.dto.PlayerInfo;
import com.cambio.room.dto.RoomInfoResponse;
import com.cambio.room.dto.SettingsInfo;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.model.Room;

/** Hand mapping between requests, the game's settings and what the lobby shows. Never exposes model objects. */
final class RoomMapper {

	private RoomMapper() {
	}

	static RoomInfoResponse info(Room room) {
		List<PlayerInfo> players = room.players().stream()
				.map(p -> new PlayerInfo(p.playerId(), p.name(), p.playerId().equals(room.hostId()), p.isConnected())).toList();
		return new RoomInfoResponse(room.code(), room.version(), room.state().name(), room.isLocked(), room.hostId(), Room.MAX_PLAYERS, players, info(room.settings()));
	}

	static SettingsInfo info(GameSettings s) {
		return new SettingsInfo(s.rounds(), s.minCircles(), s.peekSeconds(), s.stackSeconds(), s.powerSeconds(), s.turnSeconds(),
				s.wrongCambioPenalty(), s.correctCambioOthersBonus(), s.undealtPenaltyPoints(), s.seating().name(), s.reconnectSeconds(),
				s.viewSeconds(), s.lookSeconds(), s.flashSeconds());
	}

	/** Missing fields keep the value they have in {@code base}; invalid values are refused by GameSettings itself. */
	static GameSettings merge(GameSettings base, SettingsRequest r) {
		return new GameSettings(
				pick(r.rounds(), base.rounds()),
				pick(r.minCircles(), base.minCircles()),
				pick(r.peekSeconds(), base.peekSeconds()),
				pick(r.stackSeconds(), base.stackSeconds()),
				pick(r.powerSeconds(), base.powerSeconds()),
				pick(r.turnSeconds(), base.turnSeconds()),
				pick(r.wrongCambioPenalty(), base.wrongCambioPenalty()),
				pick(r.correctCambioOthersBonus(), base.correctCambioOthersBonus()),
				pick(r.undealtPenaltyPoints(), base.undealtPenaltyPoints()),
				seating(r.seating(), base.seating()),
				pick(r.reconnectSeconds(), base.reconnectSeconds()),
				pick(r.viewSeconds(), base.viewSeconds()),
				pick(r.lookSeconds(), base.lookSeconds()),
				pick(r.flashSeconds(), base.flashSeconds()));
	}

	private static Seating seating(String requested, Seating current) {
		if (requested == null) {
			return current;
		}
		try {
			return Seating.valueOf(requested);
		} catch (IllegalArgumentException unknown) {
			throw new InvalidGameSetupException("seating must be JOIN_ORDER, RANDOM_START or RANDOM_EACH_ROUND");
		}
	}

	private static int pick(Integer requested, int current) {
		return requested != null ? requested : current;
	}
}
