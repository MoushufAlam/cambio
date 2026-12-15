package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeckBuilderTest {

	@Test
	@DisplayName("DeckBuilder builds the exact sequence, first code on top")
	void deckBuilder_buildsExactSequence() {
		Deck deck = DeckBuilder.of("AS", "4H", "10D", "KC");

		assertThat(deck.size()).isEqualTo(4);
		assertThat(deck.draw().card()).isEqualTo(new Card(Rank.ACE, Suit.SPADES));
		assertThat(deck.draw().card()).isEqualTo(new Card(Rank.FOUR, Suit.HEARTS));
		assertThat(deck.draw().card()).isEqualTo(new Card(Rank.TEN, Suit.DIAMONDS));
		assertThat(deck.draw().card()).isEqualTo(new Card(Rank.KING, Suit.CLUBS));
		assertThat(deck.isEmpty()).isTrue();
	}

	@Test
	@DisplayName("DeckBuilder rejects a bad card code")
	void deckBuilder_rejectsBadCode() {
		assertThatThrownBy(() -> DeckBuilder.of("1X")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("Drawing from an empty deck is refused")
	void deck_drawFromEmptyIsRefused() {
		Deck deck = DeckBuilder.of();

		assertThatThrownBy(deck::draw).isInstanceOf(IllegalStateException.class);
	}
}
