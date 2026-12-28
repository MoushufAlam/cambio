package com.cambio.game.engine;

import java.util.List;
import java.util.Optional;

/**
 * Something that happened in the game, in the order it happened. Public events may go to everyone
 * and never contain a face-down card. Events that do carry a hidden card say who may see it through
 * {@link #visibleOnlyTo()} (H2, R-SEC-02).
 */
public sealed interface GameEvent {

	/** Empty for a public event; otherwise the one player who may see this event. */
	default Optional<String> visibleOnlyTo() {
		return Optional.empty();
	}

	/** R-PEEK-05: every start-of-round peek window has ended. */
	record PeekEnded() implements GameEvent {
	}

	record TurnStarted(String playerId) implements GameEvent {
	}

	/** The player took a card from the draw pile. Public: nobody else is told which card. */
	record DrewFromDeck(String playerId) implements GameEvent {
	}

	/** Private to the drawer: the card they drew (R-TURN-02). */
	record DrawnCardRevealed(String playerId, CardInstance card) implements GameEvent {
		@Override
		public Optional<String> visibleOnlyTo() {
			return Optional.of(playerId);
		}
	}

	/** The player took the discard top. Public: everyone already saw that card (R-DECK-01). */
	record TookDiscard(String playerId, CardInstance card) implements GameEvent {
	}

	/**
	 * The held card went into a slot and the old card went face up onto the discard pile. Public: it
	 * shows the replaced card (now on the discard pile) and never the card that went in (R-TURN-05).
	 */
	record SwappedIntoSlot(String playerId, int slot, CardInstance replacedCard) implements GameEvent {
	}

	/** The drawn card was thrown face up onto the discard pile. */
	record ThrewDrawnCard(String playerId, CardInstance card) implements GameEvent {
	}

	/** R-DECK-02: the draw pile ran out and was rebuilt from the discard pile. */
	record DrawPileReshuffled(int newDrawPileSize) implements GameEvent {
	}

	/** R-TURN-09: the turn timer ran out while the player held a card; the card went face up on the discard pile. */
	record HeldCardReleased(String playerId, CardInstance card) implements GameEvent {
	}

	enum SkipReason {
		TIMEOUT, AWAY
	}

	/** R-TURN-09: a turn was skipped. */
	record TurnSkipped(String playerId, SkipReason reason) implements GameEvent {
	}

	/** R-TURN-09: three skips in a row. */
	record PlayerMarkedAway(String playerId) implements GameEvent {
	}

	record PlayerReturned(String playerId) implements GameEvent {
	}

	/** R-TURN-06: a thrown Ace, Jack, Queen or King gave its player a power to use. */
	record PowerStarted(String playerId, Rank rank) implements GameEvent {
	}

	enum PowerSkipReason {
		/** The player chose not to use it (OQ-08). */
		SKIPPED,
		/** R-POWER-05: the time ran out. */
		EXPIRED,
		/** R-POWER-08: nobody had a card to target. */
		NO_TARGET
	}

	/** The power ended without being used (or, for an Ace, without a swap). */
	record PowerSkipped(String playerId, Rank rank, PowerSkipReason reason) implements GameEvent {
	}

	/** Private to the viewer: the card they looked at (Queen, Jack, Ace). */
	record SlotViewed(String viewerId, String ownerId, int slot, CardInstance card) implements GameEvent {
		@Override
		public Optional<String> visibleOnlyTo() {
			return Optional.of(viewerId);
		}
	}

	/** Public: who looked at which slot. It never carries the card (OQ-18). */
	record SlotLookedAt(String viewerId, String ownerId, int slot) implements GameEvent {
	}

	/** R-SETUP-07: the seats were drawn by lot; this is the new order, clockwise, starting from seat 1. */
	record SeatsShuffled(List<String> playerIds) implements GameEvent {
	}

	/** R-TURN-10: the player chose to skip their turn; it costs nothing (D-072). */
	record TurnPassed(String playerId) implements GameEvent {
	}

	/** R-CAMBIO-01: the current player called Cambio. */
	record CambioCalled(String playerId) implements GameEvent {
	}

	/** R-CAMBIO-04: the round is scored and every hand is shown. Public by rule. */
	record RoundScored(RoundSummary summary) implements GameEvent {
	}

	/** A new round was dealt (R-SETUP-06: the starter moves one seat clockwise). */
	record RoundStarted(int roundNumber, String starterId) implements GameEvent {
	}

	/** R-SCORE-05: the game is over; lowest cumulative score wins. */
	record GameEnded(List<Standing> standings) implements GameEvent {
	}

	/** R-STACK-01: everyone may now stack a card of this rank. */
	/** R-STACK-08: after a Jack the card stays visible a moment longer; nobody can stack (D-071). */
	record LookTimeStarted(long windowId) implements GameEvent {
	}

	record StackWindowOpened(long windowId, Rank rank) implements GameEvent {
	}

	record StackWindowClosed(long windowId) implements GameEvent {
	}

	/** R-STACK-04: a correct stack. The card is now face up on the discard pile and the slot is empty. */
	record CardStacked(String playerId, int slot, CardInstance card) implements GameEvent {
	}

	/** R-STACK-05, R-PEN-03: a wrong stack. The card is shown to everyone for a moment and stays in its slot. */
	record WrongStackRevealed(String playerId, int slot, CardInstance card) implements GameEvent {
	}

	/** R-PEN-01: a penalty card became a new slot. Nobody, not even its owner, is told which card. */
	record PenaltyCardDealt(String playerId, int slot) implements GameEvent {
	}

	/** R-PEN-02: no penalty card was available, so the player got points instead. */
	record PenaltyPointsGiven(String playerId, int points) implements GameEvent {
	}

	/** R-CAMBIO-06: this player emptied their hand first, which ends the round. */
	record RoundEndedByEmptyHand(String playerId) implements GameEvent {
	}

	/** R-ROOM-08: the player left for good; that many cards went face down under the draw pile. */
	record PlayerLeft(String playerId, int cardsReturned) implements GameEvent {
	}

	/** R-ROOM-08: fewer than two players are left. */
	record GameEndedTooFewPlayers() implements GameEvent {
	}

	/** R-POWER-07: two slots swapped places. Public, and never carries a card. */
	record SlotsSwapped(String playerA, int slotA, String playerB, int slotB) implements GameEvent {
	}
}
