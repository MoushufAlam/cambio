package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.cambio.game.engine.GameEvent.RoundScored;
import com.cambio.game.engine.RoundSummary.PlayerRoundResult;

/**
 * The rules of the fuzz test: facts that must hold after every single action of any game. Throws
 * IllegalStateException with a plain message when one is broken. It does not use the engine's own
 * scoring code: totals and adjustments are recomputed here from the rules.
 */
final class SimInvariants {

	private final Map<String, Integer> handSizes = new HashMap<>();
	private final Map<String, Integer> expectedCumulative = new HashMap<>();
	private int round = 1;

	void afterAction(Game game, List<GameEvent> events) {
		everyCardIsAccountedFor(game);
		slotsNeverMoveOrVanish(game);
		for (GameEvent event : events) {
			if (event instanceof RoundScored scored) {
				scoresMatchTheRules(game, scored.summary());
			}
		}
		if (game.phase() == Phase.GAME_OVER) {
			standingsAreSound(game);
		}
	}

	// R-SETUP-01: 52 cards, each in exactly one place.
	private static void everyCardIsAccountedFor(Game game) {
		List<CardInstance> all = new ArrayList<>();
		for (PlayerState player : game.players()) {
			player.hand().slots().stream().filter(Slot::isOccupied).forEach(s -> all.add(s.card()));
		}
		all.addAll(game.drawPile().cardsTopFirst());
		all.addAll(game.discardCardsBottomFirst());
		if (game.heldCard() != null) {
			all.add(game.heldCard());
		}
		require(all.size() == 52, "expected 52 cards in the game but found " + all.size());
		Set<String> ids = new HashSet<>();
		Set<Card> kinds = new HashSet<>();
		for (CardInstance card : all) {
			require(ids.add(card.id()), "card instance id appears twice: " + card.id());
			require(kinds.add(card.card()), "the same card appears twice: " + CardText.of(card));
		}
	}

	// R-TURN-07: slot numbers are 1, 2, 3 ... in order, and a hand never loses a slot during a round.
	private void slotsNeverMoveOrVanish(Game game) {
		if (game.roundNumber() != round) {
			round = game.roundNumber();
			handSizes.clear();
		}
		for (PlayerState player : game.players()) {
			List<Slot> slots = player.hand().slots();
			for (int i = 0; i < slots.size(); i++) {
				require(slots.get(i).index() == i + 1, player.playerId() + " slot " + (i + 1) + " is numbered " + slots.get(i).index());
			}
			int before = handSizes.getOrDefault(player.playerId(), 0);
			require(slots.size() >= before, player.playerId() + " lost a slot: " + before + " -> " + slots.size());
			handSizes.put(player.playerId(), slots.size());
		}
	}

	// R-SCORE-02 to R-SCORE-05, R-CAMBIO-05: recomputed from the rules, not from the engine's scorer.
	private void scoresMatchTheRules(Game game, RoundSummary summary) {
		List<PlayerRoundResult> active = summary.players().stream().filter(p -> !p.left()).toList();
		int callerTotal = active.stream().filter(p -> p.playerId().equals(summary.callerId())).findFirst().orElseThrow().total();
		boolean correct = active.stream().filter(p -> !p.playerId().equals(summary.callerId())).allMatch(p -> p.total() > callerTotal);
		require(summary.callerCorrect() == correct, "round " + summary.roundNumber() + ": caller judged " + summary.callerCorrect() + " but should be " + correct);
		for (PlayerRoundResult result : summary.players()) {
			PlayerState player = game.playerById(result.playerId());
			if (result.left()) {
				require(result.roundScore() == 0, result.playerId() + " left but has a round score");
				continue;
			}
			int cardSum = result.slots().stream().mapToInt(s -> CardValue.of(s.card())).sum();
			require(result.total() == cardSum, result.playerId() + " total " + result.total() + " is not the card sum " + cardSum);
			int handSum = player.hand().slots().stream().filter(Slot::isOccupied).mapToInt(s -> CardValue.of(s.card().card())).sum();
			require(result.total() == handSum, result.playerId() + " total " + result.total() + " differs from the hand " + handSum);
			boolean caller = result.playerId().equals(summary.callerId());
			int adjustment = player.penaltyPoints() + (caller && !correct ? game.settings().wrongCambioPenalty() : 0)
					+ (!caller && correct ? game.settings().correctCambioOthersBonus() : 0);
			require(result.adjustment() == adjustment, result.playerId() + " adjustment " + result.adjustment() + " should be " + adjustment);
			require(result.roundScore() == result.total() + result.adjustment(), result.playerId() + " round score is not total + adjustment");
			int cumulative = expectedCumulative.merge(result.playerId(), result.roundScore(), Integer::sum);
			require(result.cumulativeScore() == cumulative, result.playerId() + " cumulative " + result.cumulativeScore() + " should be " + cumulative);
			require(player.cumulativeScore() == cumulative, result.playerId() + " player cumulative differs");
		}
	}

	// R-SCORE-05: at least one winner, every winner has the lowest total, nobody who left wins.
	private static void standingsAreSound(Game game) {
		List<Standing> standings = game.finalStandings();
		require(standings != null, "the game is over but there are no final standings");
		List<Standing> stayed = standings.stream().filter(s -> !s.left()).toList();
		int lowest = stayed.stream().mapToInt(Standing::cumulativeScore).min().orElseThrow();
		require(stayed.stream().anyMatch(Standing::winner), "nobody won");
		for (Standing standing : standings) {
			require(standing.winner() == (!standing.left() && standing.cumulativeScore() == lowest),
					standing.playerId() + " winner flag is wrong");
		}
	}

	private static void require(boolean ok, String message) {
		if (!ok) {
			throw new IllegalStateException(message);
		}
	}
}
