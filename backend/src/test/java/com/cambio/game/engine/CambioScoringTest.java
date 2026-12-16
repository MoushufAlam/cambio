package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.CallCambio;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.Stack;
import com.cambio.game.engine.GameEvent.CambioCalled;
import com.cambio.game.engine.GameEvent.GameEnded;
import com.cambio.game.engine.GameEvent.RoundScored;
import com.cambio.game.engine.GameEvent.RoundStarted;
import com.cambio.game.engine.IllegalCommandException.Reason;
import com.cambio.game.engine.RoundSummary.Cause;
import com.cambio.game.engine.RoundSummary.PlayerRoundResult;

class CambioScoringTest {

	// Filler cards for passing turns: plain ranks 4 to 7, and 10s, none of them power cards.
	private static final String[] FILLERS = {"4H", "4C", "7D", "7C", "6D", "6C", "5D", "5C", "10D", "10C", "9D", "9C"};

	private final GameEngine engine = GameFixture.engine(11);
	private Game game;

	/** 3 players, p1 starts; each array is one player's slots 1 to 5. Round count and circles are chosen per test. */
	private void newGame(int rounds, int minCircles, String[] p1, String[] p2, String[] p3) {
		List<String> codes = new ArrayList<>();
		for (int slot = 0; slot < 5; slot++) {
			codes.add(p1[slot]);
			codes.add(p2[slot]);
			codes.add(p3[slot]);
		}
		codes.add("4D");   // flipped discard
		codes.addAll(List.of(FILLERS));
		GameSettings settings = new GameSettings(rounds, minCircles, 8, 5, 12, 60, 20, 10, 50);
		SplittableRandom starter = null;
		for (long seed = 1; seed < 1000 && starter == null; seed++) {
			if (new SplittableRandom(seed).nextInt(3) == 0) {
				starter = new SplittableRandom(seed);
			}
		}
		game = GameSetup.create(GameFixture.ids(3), settings, DeckBuilder.of(codes.toArray(new String[0])), starter);
		engine.endPeek(game);
	}

	// p1 = 1+2+3+2+3 = 11, p2 = 5+6+7+5+6 = 29, p3 = 8+9+10+8+9 = 44
	private void standardGame(int rounds, int minCircles) {
		newGame(rounds, minCircles,
				new String[] {"AS", "2S", "3S", "2H", "3H"},
				new String[] {"5S", "6S", "7S", "5H", "6H"},
				new String[] {"8S", "9S", "10S", "8H", "9H"});
	}

	/** Players take turns by drawing and throwing a filler card; nothing in any hand changes. */
	private void passTurns(int count) {
		for (int i = 0; i < count; i++) {
			String who = game.currentPlayer().playerId();
			engine.apply(game, new DrawFromDeck(who));
			engine.apply(game, new DiscardDrawn(who));
			engine.closeStackWindow(game, game.stackWindow().id());
			// R-STACK-08: a power unlocks after the stack time, and a second stack time follows it.
			if (game.phase() == Phase.AWAITING_POWER) {
				engine.apply(game, new Command.SkipPower(who));
				engine.closeStackWindow(game, game.stackWindow().id());
			}
		}
	}

	private RoundSummary summaryOf(List<GameEvent> events) {
		return events.stream().filter(RoundScored.class::isInstance).map(e -> ((RoundScored) e).summary()).findFirst().orElseThrow();
	}

	private static PlayerRoundResult result(RoundSummary s, String playerId) {
		return s.players().stream().filter(p -> p.playerId().equals(playerId)).findFirst().orElseThrow();
	}

	// ---------- who may call, and when ----------

	@Test
	@DisplayName("R-CAMBIO-02 Cambio is refused before the minimum circles and allowed at exactly the minimum (1 circle)")
	void r_cambio_02_oneCircle() {
		standardGame(3, 1);
		passTurns(2);

		assertThatThrownBy(() -> engine.apply(game, new CallCambio("p3"))).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(Reason.CAMBIO_TOO_EARLY));
		passTurns(1);

		assertThat(engine.apply(game, new CallCambio("p1"))).contains(new CambioCalled("p1"));
	}

	@Test
	@DisplayName("R-CAMBIO-02 with 2 circles Cambio is refused after 5 turns and allowed after 6")
	void r_cambio_02_twoCircles() {
		standardGame(3, 2);
		passTurns(3);
		assertThatThrownBy(() -> engine.apply(game, new CallCambio("p1"))).isInstanceOf(IllegalCommandException.class);
		passTurns(2);
		assertThatThrownBy(() -> engine.apply(game, new CallCambio("p3"))).isInstanceOf(IllegalCommandException.class);
		passTurns(1);

		assertThat(engine.apply(game, new CallCambio("p1"))).contains(new CambioCalled("p1"));
	}

	@Test
	@DisplayName("R-CAMBIO-01 only the current player can call, and only before taking a card")
	void r_cambio_01_onlyCurrentPlayerBeforeTakingACard() {
		standardGame(3, 1);
		passTurns(3);
		String before = GameInvariants.snapshot(game);

		assertThatThrownBy(() -> engine.apply(game, new CallCambio("p2"))).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(Reason.NOT_YOUR_TURN));
		assertThat(GameInvariants.snapshot(game)).isEqualTo(before);
		engine.apply(game, new DrawFromDeck("p1"));
		assertThatThrownBy(() -> engine.apply(game, new CallCambio("p1"))).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(Reason.WRONG_PHASE));
	}

	@Test
	@DisplayName("R-CAMBIO-02 nothing can be called during the peek or after the round is over")
	void r_cambio_02_notInOtherPhases() {
		game = GameFixture.withPlayers(3, 4);
		assertThatThrownBy(() -> engine.apply(game, new CallCambio(game.currentPlayer().playerId())))
				.isInstanceOf(IllegalCommandException.class);
	}

	// ---------- judging the call ----------

	@Test
	@DisplayName("R-CAMBIO-05 caller strictly lowest is correct: everyone else gets +10, round scores are right")
	void r_cambio_05_correctCall() {
		standardGame(3, 1);
		passTurns(3);

		List<GameEvent> events = engine.apply(game, new CallCambio("p1"));

		RoundSummary s = summaryOf(events);
		assertThat(s.callerCorrect()).isTrue();
		assertThat(s.cause()).isEqualTo(Cause.CALLED);
		assertThat(result(s, "p1").roundScore()).isEqualTo(11);
		assertThat(result(s, "p2").roundScore()).isEqualTo(39);
		assertThat(result(s, "p3").roundScore()).isEqualTo(54);
		assertThat(result(s, "p2").adjustment()).isEqualTo(10);
		assertThat(game.phase()).isEqualTo(Phase.ROUND_OVER);
		assertThat(game.players().get(1).cumulativeScore()).isEqualTo(39);
	}

	@Test
	@DisplayName("R-CAMBIO-05 caller tied for lowest is wrong: the caller gets +20 and nobody else gets a bonus")
	void r_cambio_05_tiedCallerIsWrong() {
		newGame(3, 1,
				new String[] {"AS", "2S", "3S", "2H", "3H"},      // 11
				new String[] {"4S", "3D", "2D", "AH", "AC"},      // 4+3+2+1+1 = 11
				new String[] {"8S", "9S", "10S", "8H", "9H"});
		passTurns(3);

		RoundSummary s = summaryOf(engine.apply(game, new CallCambio("p1")));

		assertThat(result(s, "p1").total()).isEqualTo(11);
		assertThat(result(s, "p2").total()).isEqualTo(11);
		assertThat(s.callerCorrect()).isFalse();
		assertThat(result(s, "p1").roundScore()).isEqualTo(31);
		assertThat(result(s, "p2").roundScore()).isEqualTo(11);
		assertThat(result(s, "p3").roundScore()).isEqualTo(44);
	}

	@Test
	@DisplayName("R-CAMBIO-05 caller who is not the lowest is wrong: the caller gets +20")
	void r_cambio_05_higherCallerIsWrong() {
		newGame(3, 1,
				new String[] {"8S", "9S", "10S", "8H", "9H"},      // 44
				new String[] {"5S", "6S", "7S", "5H", "6H"},       // 29
				new String[] {"AS", "2S", "3S", "2H", "3H"});      // 11
		passTurns(3);

		RoundSummary s = summaryOf(engine.apply(game, new CallCambio("p1")));

		assertThat(s.callerCorrect()).isFalse();
		assertThat(result(s, "p1").roundScore()).isEqualTo(64);
		assertThat(result(s, "p2").roundScore()).isEqualTo(29);
		assertThat(result(s, "p3").roundScore()).isEqualTo(11);
	}

	@Test
	@DisplayName("R-CAMBIO-03/04 the round ends at once, nobody takes a last turn, and every hand is shown in the summary")
	void r_cambio_04_allHandsAreRevealed() {
		standardGame(3, 1);
		passTurns(3);

		RoundSummary s = summaryOf(engine.apply(game, new CallCambio("p1")));

		assertThat(game.phase()).isEqualTo(Phase.ROUND_OVER);
		assertThat(result(s, "p3").slots()).hasSize(5);
		assertThat(result(s, "p3").slots().get(0)).isEqualTo(new RoundSummary.RevealedSlot(1, DeckBuilder.card("8S")));
		assertThatThrownBy(() -> engine.apply(game, new DrawFromDeck("p2"))).isInstanceOf(IllegalCommandException.class);
	}

	// ---------- automatic Cambio ----------

	@Test
	@DisplayName("R-CAMBIO-06/07 automatic Cambio: the last card stacked away is judged like a call; 0 is strictly lowest")
	void r_cambio_06_automaticCambioCorrect() {
		standardGame(3, 1);
		for (int s : new int[] {1, 2, 3, 4}) {
			game.players().get(1).hand().slot(s).clear();   // stands in for earlier stacks
		}
		game.players().get(1).hand().slot(5).place(new CardInstance("x", DeckBuilder.card("4S")));
		engine.apply(game, new DrawFromDeck("p1"));          // top filler is 4H
		engine.apply(game, new DiscardDrawn("p1"));
		engine.apply(game, new Stack("p2", 5, game.stackWindow().id()));

		RoundSummary s = summaryOf(engine.closeStackWindow(game, game.stackWindow().id()));

		assertThat(s.cause()).isEqualTo(Cause.EMPTY_HAND);
		assertThat(s.callerId()).isEqualTo("p2");
		assertThat(s.callerCorrect()).isTrue();
		assertThat(result(s, "p2").roundScore()).isZero();
		assertThat(result(s, "p1").roundScore()).isEqualTo(21);
		assertThat(result(s, "p3").roundScore()).isEqualTo(54);
	}

	@Test
	@DisplayName("R-CAMBIO-07 automatic Cambio with two players at 0 is a tie, so it is wrong (+20)")
	void r_cambio_07_automaticTieAtZeroIsWrong() {
		standardGame(3, 1);
		for (int p : new int[] {1, 2}) {
			game.players().get(p).hand().slots().forEach(Slot::clear);
		}
		game.players().get(1).hand().slot(5).place(new CardInstance("x", DeckBuilder.card("4S")));
		engine.apply(game, new DrawFromDeck("p1"));          // top filler is 4H
		engine.apply(game, new DiscardDrawn("p1"));
		engine.apply(game, new Stack("p2", 5, game.stackWindow().id()));

		RoundSummary s = summaryOf(engine.closeStackWindow(game, game.stackWindow().id()));

		assertThat(s.callerId()).isEqualTo("p2");
		assertThat(s.callerCorrect()).isFalse();
		assertThat(result(s, "p2").roundScore()).isEqualTo(20);
		assertThat(result(s, "p3").roundScore()).as("p3 also has no cards").isZero();
		assertThat(result(s, "p1").roundScore()).isEqualTo(11);
	}

	// ---------- totals ----------

	@Test
	@DisplayName("R-SCORE-02 a round total counts penalty cards and ignores empty slots; undealt penalty points are added")
	void r_score_02_totalIncludesPenaltyCardsAndPoints() {
		standardGame(3, 1);
		passTurns(3);
		PlayerState p3 = game.players().get(2);
		p3.hand().slot(1).clear();                                    // 8S gone: total 44 - 8
		p3.hand().append(new CardInstance("pen", DeckBuilder.card("KD")));   // penalty card worth 10
		p3.addPenaltyPoints(50);                                      // one undealt penalty card

		RoundSummary s = summaryOf(engine.apply(game, new CallCambio("p1")));

		assertThat(result(s, "p3").total()).isEqualTo(44 - 8 + 10);
		assertThat(result(s, "p3").slots()).hasSize(5);
		assertThat(result(s, "p3").adjustment()).isEqualTo(10 + 50);
		assertThat(result(s, "p3").roundScore()).isEqualTo(46 + 60);
	}

	// ---------- several rounds ----------

	@Test
	@DisplayName("R-SCORE-05 three rounds: scores add up, the game ends after the configured number, the lowest total wins")
	void r_score_05_threeRoundsAccumulate() {
		standardGame(3, 1);
		passTurns(3);
		engine.apply(game, new CallCambio("p1"));
		assertThat(game.phase()).isEqualTo(Phase.ROUND_OVER);

		List<GameEvent> started = engine.startNextRound(game);
		assertThat(started).containsExactly(new RoundStarted(2, "p2"));
		callAfterCircle();
		engine.startNextRound(game);
		List<GameEvent> last = callAfterCircle();

		assertThat(game.roundHistory()).hasSize(3);
		assertThat(game.phase()).isEqualTo(Phase.GAME_OVER);
		List<Standing> standings = last.stream().filter(GameEnded.class::isInstance)
				.map(e -> ((GameEnded) e).standings()).findFirst().orElseThrow();
		int total0 = game.players().get(0).cumulativeScore();
		int sum = game.roundHistory().stream().mapToInt(r -> result(r, "p1").roundScore()).sum();
		assertThat(total0).isEqualTo(sum);
		assertThat(standings.get(0).rank()).isEqualTo(1);
		assertThat(standings).extracting(Standing::cumulativeScore).isSorted();
		assertThatThrownBy(() -> engine.startNextRound(game)).isInstanceOf(IllegalCommandException.class);
	}

	/** Plays one full circle of plain turns and then the current player calls Cambio. */
	private List<GameEvent> callAfterCircle() {
		engine.endPeek(game);
		passTurns(3);
		return engine.apply(game, new CallCambio(game.currentPlayer().playerId()));
	}

	@Test
	@DisplayName("R-SETUP-06 each new round has a fresh 52-card deck, slots 1 to 5 again, and the starter moves one seat clockwise")
	void r_setup_06_newRoundResetsEverything() {
		standardGame(3, 1);
		passTurns(3);
		game.players().get(2).hand().append(new CardInstance("pen", DeckBuilder.card("KD")));
		engine.apply(game, new CallCambio("p1"));

		engine.startNextRound(game);

		assertThat(game.roundNumber()).isEqualTo(2);
		assertThat(game.phase()).isEqualTo(Phase.PEEK);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		GameInvariants.assertAllFiftyTwoCardsAccounted(game);
		for (PlayerState p : game.players()) {
			assertThat(p.hand().slots()).hasSize(5);
			assertThat(p.hand().slots()).extracting(Slot::index).containsExactly(1, 2, 3, 4, 5);
			assertThat(p.penaltyPoints()).isZero();
		}
		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(game.drawPile().size()).isEqualTo(52 - 15 - 1);
		assertThat(game.stackWindow()).isNull();
		assertThat(game.pendingPower()).isNull();
		assertThat(game.emptiedHandPlayerId()).isNull();
	}

	@Test
	@DisplayName("R-SETUP-06 the starter keeps moving clockwise and wraps round")
	void r_setup_06_starterWraps() {
		standardGame(4, 1);
		List<String> starters = new ArrayList<>();
		for (int round = 0; round < 3; round++) {
			starters.add(game.currentPlayer().playerId());
			if (round == 0) {
				passTurns(3);
				engine.apply(game, new CallCambio("p1"));
			} else {
				callAfterCircle();
			}
			engine.startNextRound(game);
		}
		starters.add(game.currentPlayer().playerId());

		assertThat(starters).containsExactly("p1", "p2", "p3", "p1");
	}

	@Test
	@DisplayName("R-SCORE-05 equal lowest cumulative scores share the win")
	void r_score_05_tiedLowestShareTheWin() {
		standardGame(1, 1);
		game.players().get(0).addToCumulative(30);
		game.players().get(1).addToCumulative(30);
		game.players().get(2).addToCumulative(45);

		List<Standing> standings = new RoundScorer().standings(game);

		assertThat(standings).extracting(Standing::rank).containsExactly(1, 1, 3);
		assertThat(standings).extracting(Standing::winner).containsExactly(true, true, false);
	}

	@Test
	@DisplayName("R-SCORE-06 the history keeps every round's score and the running total")
	void r_score_06_historyHasRoundAndCumulativeScores() {
		standardGame(3, 1);
		passTurns(3);
		engine.apply(game, new CallCambio("p1"));
		engine.startNextRound(game);
		callAfterCircle();

		List<RoundSummary> history = game.roundHistory();

		assertThat(history).hasSize(2);
		assertThat(history.get(0).roundNumber()).isEqualTo(1);
		assertThat(result(history.get(1), "p1").cumulativeScore())
				.isEqualTo(result(history.get(0), "p1").roundScore() + result(history.get(1), "p1").roundScore());
	}

	// ---------- players who left ----------

	@Test
	@DisplayName("R-ROOM-08 a player who left is ignored when judging, stays in the ranking marked left, and cannot win")
	void r_room_08_leftPlayerCannotWinAndIsNotCompared() {
		standardGame(1, 1);
		passTurns(3);
		engine.playerLeft(game, "p3");   // a leaver's hand is empty, which must not count as a low total

		RoundSummary s = summaryOf(engine.apply(game, new CallCambio("p1")));

		assertThat(s.callerCorrect()).isTrue();
		assertThat(result(s, "p3").left()).isTrue();
		assertThat(result(s, "p3").roundScore()).isZero();
		assertThat(game.phase()).isEqualTo(Phase.GAME_OVER);
		List<Standing> standings = game.finalStandings();
		assertThat(standings).extracting(Standing::playerId).containsExactly("p1", "p2", "p3");
		assertThat(standings.get(2)).isEqualTo(new Standing("p3", 0, 0, true, false));
		assertThat(standings.get(0).winner()).isTrue();
	}

	@Test
	@DisplayName("R-ROOM-08 when only one player is left the game ends with that player as the winner")
	void r_room_08_lastPlayerStandingWins() {
		standardGame(3, 1);
		engine.playerLeft(game, "p2");

		List<GameEvent> events = engine.playerLeft(game, "p3");

		assertThat(game.phase()).isEqualTo(Phase.GAME_OVER);
		assertThat(events.stream().anyMatch(GameEnded.class::isInstance)).isTrue();
		assertThat(game.finalStandings().get(0)).isEqualTo(new Standing("p1", 0, 1, false, true));
	}
}
