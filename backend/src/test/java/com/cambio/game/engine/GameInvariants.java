package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

/** Test helper: checks that no card is ever lost or duplicated, and fingerprints a game's state. */
public final class GameInvariants {

	private GameInvariants() {
	}

	/** All 52 cards are somewhere (a hand, the draw pile, the discard pile or a held card), each exactly once. */
	public static void assertAllFiftyTwoCardsAccounted(Game game) {
		assertCardsAccounted(game, 52);
	}

	/** Same check for a rigged deck with a different total. */
	public static void assertCardsAccounted(Game game, int expectedTotal) {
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
		if (game.heldCard() != null) {
			all.add(game.heldCard());
		}

		assertThat(all).as("total cards in the game").hasSize(expectedTotal);
		assertThat(all.stream().map(CardInstance::id).distinct().count()).as("distinct card ids").isEqualTo(expectedTotal);
		assertThat(all.stream().map(CardInstance::card).distinct().count()).as("distinct cards").isEqualTo(expectedTotal);
	}

	/** A text fingerprint of everything in the game; two equal fingerprints mean nothing changed. */
	public static String snapshot(Game game) {
		StringBuilder sb = new StringBuilder();
		sb.append("phase=").append(game.phase()).append(" current=").append(game.currentPlayer().playerId());
		for (PlayerState p : game.players()) {
			sb.append("\n").append(p.playerId()).append(" skips=").append(p.consecutiveSkips()).append(" away=")
					.append(p.isAway()).append(" left=").append(p.hasLeft()).append(" points=").append(p.penaltyPoints())
					.append(" hand=");
			for (Slot s : p.hand().slots()) {
				sb.append(s.index()).append(":").append(s.isOccupied() ? s.card().id() : "-").append(",");
			}
		}
		sb.append("\ndraw=").append(game.drawPile().cardsTopFirst());
		sb.append("\ndiscard=").append(game.discardCardsBottomFirst());
		sb.append("\nheld=").append(game.heldCard()).append(" fromDiscard=").append(game.isHeldFromDiscard());
		sb.append("\npower=").append(game.pendingPower()).append(" window=").append(game.stackWindow())
				.append(" emptied=").append(game.emptiedHandPlayerId());
		return sb.toString();
	}
}
