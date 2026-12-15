package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeckFactoryTest {

	@Test
	@DisplayName("R-SETUP-01 the standard deck has 52 distinct cards")
	void r_setup_01_fiftyTwoUniqueCards() {
		List<Card> cards = DeckFactory.standard();

		assertThat(cards).hasSize(52);
		assertThat(Set.copyOf(cards)).hasSize(52);
	}

	@Test
	@DisplayName("R-SETUP-01 no jokers: exactly 13 ranks in each of the 4 suits")
	void r_setup_01_noJokersFourSuitsThirteenRanks() {
		List<Card> cards = DeckFactory.standard();

		for (Suit suit : Suit.values()) {
			long inSuit = cards.stream().filter(c -> c.suit() == suit).count();
			assertThat(inSuit).isEqualTo(13);
		}
		for (Rank rank : Rank.values()) {
			long ofRank = cards.stream().filter(c -> c.rank() == rank).count();
			assertThat(ofRank).isEqualTo(4);
		}
	}

	@Test
	@DisplayName("R-SCORE-01 a full deck is worth 340 points")
	void r_score_01_fullDeckTotal() {
		int total = DeckFactory.standard().stream().mapToInt(CardValue::of).sum();

		// 4 suits x (1+2+...+9 = 45, plus 10+10+10+10 = 40) = 4 x 85
		assertThat(total).isEqualTo(340);
	}

	@Test
	@DisplayName("R-SEC-04 card instance ids are unique within a game")
	void r_sec_04_idsAreUnique() {
		List<CardInstance> deck = DeckFactory.newGameDeck(new SplittableRandom(1));

		Set<String> ids = deck.stream().map(CardInstance::id).collect(Collectors.toSet());
		assertThat(ids).hasSize(52);
		assertThat(deck.stream().map(CardInstance::card).collect(Collectors.toSet())).hasSize(52);
	}

	@Test
	@DisplayName("R-SEC-04 instance ids do not follow deck order, so they reveal nothing about it")
	void r_sec_04_idsShowNoSortedPattern() {
		for (long seed = 1; seed <= 20; seed++) {
			List<String> ids = DeckFactory.newGameDeck(new SplittableRandom(seed)).stream()
					.map(CardInstance::id).toList();
			List<String> ascending = new ArrayList<>(ids);
			Collections.sort(ascending);
			List<String> descending = new ArrayList<>(ascending);
			Collections.reverse(descending);

			assertThat(ids).as("seed %d ids sorted ascending", seed).isNotEqualTo(ascending);
			assertThat(ids).as("seed %d ids sorted descending", seed).isNotEqualTo(descending);
		}
	}

	@Test
	@DisplayName("R-SEC-04 the same card gets a different id in a different game")
	void r_sec_04_idsAreNotDerivedFromTheCard() {
		List<CardInstance> gameA = DeckFactory.newGameDeck(new SplittableRandom(1));
		List<CardInstance> gameB = DeckFactory.newGameDeck(new SplittableRandom(2));

		for (int i = 0; i < 52; i++) {
			assertThat(gameA.get(i).card()).isEqualTo(gameB.get(i).card());
			assertThat(gameA.get(i).id()).isNotEqualTo(gameB.get(i).id());
		}
	}

	@Test
	@DisplayName("H2 a card instance never prints its card, only its id")
	void h2_toStringHidesTheCard() {
		CardInstance instance = new CardInstance("abc123", new Card(Rank.QUEEN, Suit.HEARTS));

		assertThat(instance.toString()).isEqualTo("CardInstance[abc123]");
		assertThat(instance.toString()).doesNotContainIgnoringCase("queen").doesNotContainIgnoringCase("hearts");
	}
}
