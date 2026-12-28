package com.cambio.game.engine;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.cambio.game.dto.EventView;
import com.cambio.game.engine.GameEvent.*;

/**
 * Turns engine events into what one player may be told. Events addressed to another player are dropped;
 * a card is only written out where the rules make it public (a face-up discard, a wrong stack) or
 * private to the viewer (their own draw or view).
 */
public final class EventProjector {

	public List<EventView> project(List<GameEvent> events, String viewerId) {
		return events.stream()
				.filter(e -> e.visibleOnlyTo().isEmpty() || e.visibleOnlyTo().get().equals(viewerId))
				.map(EventProjector::view).toList();
	}

	private static EventView view(GameEvent event) {
		return switch (event) {
			case PeekEnded e -> of("PEEK_ENDED");
			case TurnStarted e -> of("TURN_STARTED", "playerId", e.playerId());
			case DrewFromDeck e -> of("DREW_FROM_DECK", "playerId", e.playerId());
			case DrawnCardRevealed e -> withCard(of("DRAWN_CARD", "playerId", e.playerId()), e.card());
			case TookDiscard e -> withCard(of("TOOK_DISCARD", "playerId", e.playerId()), e.card());
			case SwappedIntoSlot e -> withCard(of("SWAPPED_INTO_SLOT", "playerId", e.playerId(), "slot", num(e.slot())), e.replacedCard());
			case ThrewDrawnCard e -> withCard(of("THREW_DRAWN_CARD", "playerId", e.playerId()), e.card());
			case DrawPileReshuffled e -> of("DRAW_PILE_RESHUFFLED", "newSize", num(e.newDrawPileSize()));
			case HeldCardReleased e -> withCard(of("HELD_CARD_RELEASED", "playerId", e.playerId()), e.card());
			case TurnSkipped e -> of("TURN_SKIPPED", "playerId", e.playerId(), "reason", e.reason().name());
			case PlayerMarkedAway e -> of("PLAYER_MARKED_AWAY", "playerId", e.playerId());
			case PlayerReturned e -> of("PLAYER_RETURNED", "playerId", e.playerId());
			case PowerStarted e -> of("POWER_STARTED", "playerId", e.playerId(), "rank", e.rank().name());
			case PowerSkipped e -> of("POWER_SKIPPED", "playerId", e.playerId(), "rank", e.rank().name(), "reason", e.reason().name());
			case SlotViewed e -> withCard(of("SLOT_VIEWED", "viewerId", e.viewerId(), "ownerId", e.ownerId(), "slot", num(e.slot())), e.card());
			case SlotLookedAt e -> of("SLOT_LOOKED_AT", "viewerId", e.viewerId(), "ownerId", e.ownerId(), "slot", num(e.slot()));
			case SlotsSwapped e -> of("SLOTS_SWAPPED", "playerA", e.playerA(), "slotA", num(e.slotA()), "playerB", e.playerB(), "slotB", num(e.slotB()));
			case LookTimeStarted e -> of("LOOK_TIME_STARTED", "windowId", String.valueOf(e.windowId()));
			case StackWindowOpened e -> of("STACK_WINDOW_OPENED", "windowId", String.valueOf(e.windowId()), "rank", e.rank().name());
			case StackWindowClosed e -> of("STACK_WINDOW_CLOSED", "windowId", String.valueOf(e.windowId()));
			case CardStacked e -> withCard(of("CARD_STACKED", "playerId", e.playerId(), "slot", num(e.slot())), e.card());
			case WrongStackRevealed e -> withCard(of("WRONG_STACK_REVEALED", "playerId", e.playerId(), "slot", num(e.slot())), e.card());
			case PenaltyCardDealt e -> of("PENALTY_CARD_DEALT", "playerId", e.playerId(), "slot", num(e.slot()));
			case PenaltyPointsGiven e -> of("PENALTY_POINTS_GIVEN", "playerId", e.playerId(), "points", num(e.points()));
			case RoundEndedByEmptyHand e -> of("ROUND_ENDED_BY_EMPTY_HAND", "playerId", e.playerId());
			case SeatsShuffled e -> of("SEATS_SHUFFLED", "order", String.join(",", e.playerIds()));
			case TurnPassed e -> of("TURN_PASSED", "playerId", e.playerId());
			case CambioCalled e -> of("CAMBIO_CALLED", "playerId", e.playerId());
			case RoundScored e -> of("ROUND_SCORED", "round", num(e.summary().roundNumber()), "callerId", e.summary().callerId(),
					"callerCorrect", String.valueOf(e.summary().callerCorrect()));
			case RoundStarted e -> of("ROUND_STARTED", "round", num(e.roundNumber()), "starterId", e.starterId());
			case GameEnded e -> of("GAME_ENDED", "winners", String.join(",", e.standings().stream().filter(Standing::winner).map(Standing::playerId).toList()));
			case PlayerLeft e -> of("PLAYER_LEFT", "playerId", e.playerId(), "cardsReturned", num(e.cardsReturned()));
			case GameEndedTooFewPlayers e -> of("GAME_ENDED_TOO_FEW_PLAYERS");
		};
	}

	private static String num(int value) {
		return String.valueOf(value);
	}

	private static EventView of(String type, String... keyValues) {
		Map<String, String> data = new LinkedHashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			data.put(keyValues[i], keyValues[i + 1]);
		}
		return new EventView(type, data);
	}

	/** Only called for cards the rules make public or private to the viewer (see the class comment). */
	private static EventView withCard(EventView view, CardInstance card) {
		Map<String, String> data = new LinkedHashMap<>(view.data());
		data.put("rank", card.card().rank().name());
		data.put("suit", card.card().suit().name());
		return new EventView(view.type(), data);
	}
}
