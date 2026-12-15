package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeckShufflerTest {

	private static List<Card> shuffled(long seed) {
		return new DeckShuffler(new SplittableRandom(seed)).shuffle(DeckFactory.standard());
	}

	@Test
	@DisplayName("R-DECK-04 the same seed gives the same order")
	void r_deck_04_sameSeedSameOrder() {
		assertThat(shuffled(42)).isEqualTo(shuffled(42));
	}

	@Test
	@DisplayName("R-DECK-04 different seeds give different orders")
	void r_deck_04_differentSeedsDifferentOrders() {
		assertThat(shuffled(1)).isNotEqualTo(shuffled(2));
	}

	@Test
	@DisplayName("R-DECK-04 shuffling keeps all 52 cards, none lost or duplicated")
	void r_deck_04_shuffleKeepsAllCards() {
		List<Card> original = DeckFactory.standard();
		List<Card> result = shuffled(7);

		assertThat(result).hasSize(52).containsExactlyInAnyOrderElementsOf(original);
	}

	@Test
	@DisplayName("R-DECK-04 shuffling actually changes the order")
	void r_deck_04_shuffleMovesCards() {
		assertThat(shuffled(7)).isNotEqualTo(DeckFactory.standard());
	}

	@Test
	@DisplayName("R-DECK-04 shuffling does not change the list it was given")
	void r_deck_04_inputIsNotModified() {
		List<Card> original = DeckFactory.standard();
		List<Card> copy = List.copyOf(original);

		new DeckShuffler(new SplittableRandom(3)).shuffle(original);

		assertThat(original).isEqualTo(copy);
	}

	@Test
	@DisplayName("R-DECK-04 a shuffled game deck keeps every card instance")
	void r_deck_04_shuffledInstancesKeepIds() {
		List<CardInstance> deck = DeckFactory.newGameDeck(new SplittableRandom(5));
		List<CardInstance> result = new DeckShuffler(new SplittableRandom(6)).shuffle(deck);

		assertThat(result).containsExactlyInAnyOrderElementsOf(deck);
	}
}
