package com.cambio.game.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.SecureRandom;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import com.cambio.game.engine.GameInvariants;
import com.cambio.game.engine.GameSettings;
import com.cambio.room.model.RoomPlayer;

class GameFactoryTest {

	private static String deal(String profile, Long seed) {
		MockEnvironment environment = new MockEnvironment();
		environment.setActiveProfiles(profile);
		List<RoomPlayer> players = List.of(new RoomPlayer("p_1", "A", new byte[1]), new RoomPlayer("p_2", "B", new byte[1]));
		return GameInvariants.snapshot(new GameFactory(new SecureRandom(), environment, seed).create("AAAAA", players, GameSettings.defaults(1)).game());
	}

	@Test
	@DisplayName("R-SEC-05 a fixed seed repeats the deal under dev and test but is ignored in prod")
	void r_sec_05_fixedSeedOnlyOutsideProd() {
		assertThat(deal("dev", 7L)).isEqualTo(deal("dev", 7L)).isEqualTo(deal("test", 7L));
		assertThat(deal("prod", 7L)).isNotEqualTo(deal("prod", 7L));
	}

	@Test
	@DisplayName("R-DECK-04 without a fixed seed every game is dealt differently")
	void r_deck_04_gamesDiffer() {
		assertThat(deal("test", null)).isNotEqualTo(deal("test", null));
	}
}
