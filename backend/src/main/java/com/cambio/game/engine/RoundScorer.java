package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.cambio.game.engine.RoundSummary.Cause;
import com.cambio.game.engine.RoundSummary.PlayerRoundResult;
import com.cambio.game.engine.RoundSummary.RevealedSlot;

/** Works out the scores of a finished round and the final ranking. One job: the arithmetic of RULES.md section 10. */
final class RoundScorer {

	/** Scores the round, adds each round score to the player's cumulative score and returns the summary. */
	RoundSummary scoreRound(Game game, String callerId, Cause cause) {
		List<PlayerState> active = game.players().stream().filter(p -> !p.hasLeft()).toList();
		int callerTotal = total(game.playerById(callerId));
		// R-CAMBIO-05: strictly lowest, so a tie is a wrong call. Players who left are not compared.
		boolean correct = active.stream().filter(p -> !p.playerId().equals(callerId)).allMatch(p -> total(p) > callerTotal);

		List<PlayerRoundResult> results = new ArrayList<>();
		for (PlayerState player : game.players()) {
			results.add(player.hasLeft() ? leftResult(player) : activeResult(game, player, callerId, correct));
		}
		return new RoundSummary(game.roundNumber(), callerId, cause, correct, results);
	}

	private PlayerRoundResult activeResult(Game game, PlayerState player, String callerId, boolean correct) {
		boolean isCaller = player.playerId().equals(callerId);
		int adjustment = player.penaltyPoints();
		if (isCaller && !correct) {
			adjustment += game.settings().wrongCambioPenalty();        // R-SCORE-03
		}
		if (!isCaller && correct) {
			adjustment += game.settings().correctCambioOthersBonus();  // R-SCORE-04
		}
		int total = total(player);
		int roundScore = total + adjustment;
		player.addToCumulative(roundScore);
		List<RevealedSlot> slots = player.hand().slots().stream().filter(Slot::isOccupied)
				.map(s -> new RevealedSlot(s.index(), s.card().card())).toList();
		return new PlayerRoundResult(player.playerId(), false, slots, total, adjustment, roundScore, player.cumulativeScore());
	}

	private static PlayerRoundResult leftResult(PlayerState player) {
		return new PlayerRoundResult(player.playerId(), true, List.of(), 0, 0, 0, player.cumulativeScore());
	}

	/** R-SCORE-02: empty slots count 0; penalty cards are slots like any other. */
	static int total(PlayerState player) {
		return player.hand().slots().stream().filter(Slot::isOccupied).mapToInt(s -> CardValue.of(s.card().card())).sum();
	}

	/** R-SCORE-05: lowest cumulative score wins; equal lowest scores share the win; players who left cannot win. */
	List<Standing> standings(Game game) {
		List<PlayerState> active = game.players().stream().filter(p -> !p.hasLeft())
				.sorted(Comparator.comparingInt(PlayerState::cumulativeScore)).toList();
		List<Standing> standings = new ArrayList<>();
		for (PlayerState player : active) {
			long better = active.stream().filter(p -> p.cumulativeScore() < player.cumulativeScore()).count();
			int rank = (int) better + 1;
			standings.add(new Standing(player.playerId(), player.cumulativeScore(), rank, false, rank == 1));
		}
		game.players().stream().filter(PlayerState::hasLeft)
				.forEach(p -> standings.add(new Standing(p.playerId(), p.cumulativeScore(), 0, true, false)));
		return standings;
	}
}
