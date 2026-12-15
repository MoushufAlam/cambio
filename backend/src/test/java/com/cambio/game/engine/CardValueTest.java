package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CardValueTest {

	@ParameterizedTest(name = "{0} is worth {1}")
	@CsvSource({
			"ACE,1", "TWO,2", "THREE,3", "FOUR,4", "FIVE,5", "SIX,6", "SEVEN,7",
			"EIGHT,8", "NINE,9", "TEN,10", "JACK,10", "QUEEN,10", "KING,10"
	})
	@DisplayName("R-SCORE-01 card values: Ace 1, 2 to 10 face value, Jack/Queen/King 10")
	void r_score_01_valueTable(Rank rank, int expected) {
		assertThat(CardValue.of(rank)).isEqualTo(expected);
	}

	@Test
	@DisplayName("R-SCORE-01 value does not depend on suit")
	void r_score_01_suitDoesNotChangeValue() {
		for (Suit suit : Suit.values()) {
			assertThat(CardValue.of(new Card(Rank.SEVEN, suit))).isEqualTo(7);
		}
	}

	@Test
	@DisplayName("R-SCORE-01 the value table covers every rank")
	void r_score_01_everyRankHasAValue() {
		for (Rank rank : Rank.values()) {
			assertThat(CardValue.of(rank)).isBetween(1, 10);
		}
	}
}
