package com.cambio.game.engine;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Creates a game: checks the table, shuffles, deals, flips the first discard and picks who starts. */
public final class GameSetup {

	static final int MIN_PLAYERS = 2;
	static final int MAX_PLAYERS = 8;
	static final int CARDS_PER_PLAYER = 5;

	private GameSetup() {
	}

	/** Normal start: a freshly shuffled 52-card deck. */
	public static Game create(List<String> playerIds, GameSettings settings, RandomGenerator random) {
		Deck deck = new Deck(shuffledDeck(random));
		return create(playerIds, settings, deck, random);
	}

	/** Start with a given deck (for tests that need exact cards). The random source only picks the starter. */
	public static Game create(List<String> playerIds, GameSettings settings, Deck deck, RandomGenerator random) {
		checkPlayers(playerIds);
		// R-SETUP-07: unless the host chose the join order, the seats are drawn by lot.
		List<String> seated = settings.seating() == Seating.JOIN_ORDER ? playerIds : new DeckShuffler(random).shuffle(playerIds);
		List<PlayerState> players = seated.stream().map(PlayerState::new).toList();
		deal(players, deck);
		// R-SETUP-04: the top card flips to start the discard pile; no power, no stack window.
		Game game = new Game(settings, players, deck, random.nextInt(players.size()));
		game.putOnDiscard(deck.draw());
		return game;
	}

	// R-SETUP-02: 2 to 8 players, each with a distinct non-blank id.
	private static void checkPlayers(List<String> playerIds) {
		if (playerIds == null || playerIds.size() < MIN_PLAYERS || playerIds.size() > MAX_PLAYERS) {
			throw new InvalidGameSetupException("A game needs 2 to 8 players");
		}
		Set<String> seen = new HashSet<>();
		for (String id : playerIds) {
			if (id == null || id.isBlank() || !seen.add(id)) {
				throw new InvalidGameSetupException("Player ids must be non-blank and different");
			}
		}
	}

	/** A full 52-card deck with fresh random ids, shuffled. */
	static List<CardInstance> shuffledDeck(RandomGenerator random) {
		return new DeckShuffler(random).shuffle(DeckFactory.newGameDeck(random));
	}

	// R-SETUP-03: 5 cards each, dealt one at a time in seat order, into slots 1 to 5.
	static void deal(List<PlayerState> players, Deck deck) {
		for (int round = 0; round < CARDS_PER_PLAYER; round++) {
			for (PlayerState player : players) {
				player.hand().append(deck.draw());
			}
		}
	}
}
