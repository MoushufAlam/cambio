package com.cambio.game.service;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import com.cambio.game.engine.GameEngine;
import com.cambio.game.engine.GameSettings;
import com.cambio.game.engine.GameSetup;
import com.cambio.game.model.GameSession;
import com.cambio.room.model.RoomPlayer;

/** Deals new games from a secret random seed (R-DECK-04). A fixed seed is honoured only under dev and test. */
@Component
public class GameFactory {

	private static final Logger log = LoggerFactory.getLogger(GameFactory.class);

	private final SecureRandom secureRandom;
	private final boolean dev;
	private final Long fixedSeed;

	public GameFactory(SecureRandom secureRandom, Environment environment, @Value("${cambio.fixed-seed:#{null}}") Long fixedSeed) {
		this.secureRandom = secureRandom;
		this.dev = environment.acceptsProfiles(Profiles.of("dev"));
		this.fixedSeed = environment.acceptsProfiles(Profiles.of("dev | test")) ? fixedSeed : null;
	}

	public GameSession create(String roomCode, List<RoomPlayer> players, GameSettings settings) {
		long seed = fixedSeed != null ? fixedSeed : secureRandom.nextLong();
		if (dev) {
			log.debug("GAME_SEED room={} seed={}", roomCode, seed);   // a seed reveals the deck: dev only
		}
		SplittableRandom random = new SplittableRandom(seed);
		return new GameSession(new GameEngine(random), GameSetup.create(ids(players), settings, random), names(players));
	}

	protected static List<String> ids(List<RoomPlayer> players) {
		return players.stream().map(RoomPlayer::playerId).toList();
	}

	protected static Map<String, String> names(List<RoomPlayer> players) {
		Map<String, String> names = new LinkedHashMap<>();
		players.forEach(p -> names.put(p.playerId(), p.name()));
		return names;
	}
}
