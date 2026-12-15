package com.cambio.game.service;

import java.security.SecureRandom;
import java.util.List;
import java.util.SplittableRandom;

import org.springframework.mock.env.MockEnvironment;

import com.cambio.game.engine.DeckBuilder;
import com.cambio.game.engine.GameEngine;
import com.cambio.game.engine.GameSettings;
import com.cambio.game.engine.GameSetup;
import com.cambio.game.model.GameSession;
import com.cambio.room.model.RoomPlayer;

/** Test helper: deals from an exact deck and lets the first seat start. */
public class RiggedGameFactory extends GameFactory {

	private volatile String[] topFirst;

	public RiggedGameFactory() {
		super(new SecureRandom(), new MockEnvironment(), null);
	}

	public void useDeck(String... topFirstCodes) {
		this.topFirst = topFirstCodes;
	}

	@Override
	public GameSession create(String roomCode, List<RoomPlayer> players, GameSettings settings) {
		long seed = 1;
		while (new SplittableRandom(seed).nextInt(players.size()) != 0) {
			seed++;
		}
		return new GameSession(new GameEngine(new SplittableRandom(99)),
				GameSetup.create(ids(players), settings, DeckBuilder.of(topFirst), new SplittableRandom(seed)), names(players));
	}
}
