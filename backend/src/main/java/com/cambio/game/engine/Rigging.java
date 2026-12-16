package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Sets up exact cards for the dev sandbox page. A normal game never goes through here: it is dealt by
 * {@link GameSetup} from a secret shuffle.
 */
public final class Rigging {

	private Rigging() {
	}

	/**
	 * A game where each player holds the given cards and the given card starts the discard pile. A null
	 * means "any card". The first player starts and the peek is still to come.
	 *
	 * @param hands    five entries per player, in seat order
	 * @param drawPile the whole draw pile, top first; the cards not used anywhere then lie under the discard top,
	 *                 where a reshuffle finds them. Null means every remaining card, shuffled.
	 */
	public static Game deal(List<String> playerIds, GameSettings settings, List<List<Card>> hands, Card discardTop,
			List<Card> drawPile, RandomGenerator random) {
		if (hands.size() != playerIds.size() || hands.stream().anyMatch(h -> h.size() != GameSetup.CARDS_PER_PLAYER)) {
			throw new InvalidGameSetupException("Every player needs exactly 5 entries");
		}
		List<CardInstance> rest = new ArrayList<>(GameSetup.shuffledDeck(random));
		// Named cards are taken out first, so an "any card" slot cannot use one up.
		List<List<CardInstance>> named = hands.stream()
				.map(hand -> hand.stream().map(card -> card == null ? null : take(rest, card)).toList()).toList();
		CardInstance top = discardTop == null ? null : take(rest, discardTop);
		List<CardInstance> pile = drawPile == null ? null : drawPile.stream().map(card -> take(rest, card)).toList();
		List<PlayerState> players = playerIds.stream().map(PlayerState::new).toList();
		for (int p = 0; p < players.size(); p++) {
			for (CardInstance card : named.get(p)) {
				players.get(p).hand().append(card != null ? card : rest.remove(0));
			}
		}
		CardInstance first = top != null ? top : rest.remove(0);
		Game game = new Game(settings, players, new Deck(pile == null ? rest : pile), 0);
		if (pile != null) {
			rest.forEach(game::putOnDiscard);
		}
		game.putOnDiscard(first);
		return game;
	}

	/** Makes the next card drawn one of this rank. False if the draw pile has none. */
	public static boolean putOnTop(Game game, Rank rank) {
		return game.drawPile().moveToTop(rank);
	}

	private static CardInstance take(List<CardInstance> from, Card wanted) {
		for (int i = 0; i < from.size(); i++) {
			if (from.get(i).card().equals(wanted)) {
				return from.remove(i);
			}
		}
		throw new InvalidGameSetupException("The same card was picked twice");
	}
}
