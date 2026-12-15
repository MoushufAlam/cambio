package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

/** Test helper: checks that no card is ever lost or duplicated. Later steps call it after every action. */
public final class GameInvariants {

	private GameInvariants() {
	}

	/** All 52 cards are somewhere (a hand, the draw pile or the discard pile), each exactly once. */
	public static void assertAllFiftyTwoCardsAccounted(Game game) {
		List<CardInstance> all = new ArrayList<>();
		for (PlayerState player : game.players()) {
			for (Slot slot : player.hand().slots()) {
				if (slot.isOccupied()) {
					all.add(slot.card());
				}
			}
		}
		all.addAll(game.drawPile().cardsTopFirst());
		all.addAll(game.discardCardsBottomFirst());

		assertThat(all).as("total cards in the game").hasSize(52);
		assertThat(all.stream().map(CardInstance::id).distinct().count()).as("distinct card ids").isEqualTo(52);
		assertThat(all.stream().map(CardInstance::card).distinct().count()).as("distinct cards").isEqualTo(52);
	}
}
