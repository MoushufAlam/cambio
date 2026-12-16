package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.CallCambio;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.GameEvent.SeatsShuffled;
import com.cambio.game.engine.GameEvent.RoundStarted;

/** R-SETUP-07: the host may have the seats drawn by lot. */
class SeatingTest {

	private static List<String> seatOrder(Game game) {
		return game.players().stream().map(PlayerState::playerId).toList();
	}

	private static Game start(int players, long seed, Seating seating, int rounds) {
		return GameSetup.create(GameFixture.ids(players), GameSettings.defaults(rounds).withSeating(seating), new SplittableRandom(seed));
	}

	@Test
	@DisplayName("R-SETUP-07 join order keeps the seats exactly as the players joined")
	void r_setup_07_joinOrderKeepsTheSeats() {
		for (long seed = 1; seed <= 30; seed++) {
			assertThat(seatOrder(start(6, seed, Seating.JOIN_ORDER, 2))).isEqualTo(GameFixture.ids(6));
		}
	}

	@Test
	@DisplayName("R-SETUP-07 random seating at the start is a fair shuffle: same players, different orders, every seat reachable")
	void r_setup_07_randomStartShufflesTheSeats() {
		var orders = new HashSet<List<String>>();
		var firstSeat = new HashSet<String>();
		for (long seed = 1; seed <= 300; seed++) {
			List<String> order = seatOrder(start(5, seed, Seating.RANDOM_START, 2));
			assertThat(order).containsExactlyInAnyOrderElementsOf(GameFixture.ids(5));
			orders.add(order);
			firstSeat.add(order.get(0));
		}

		assertThat(orders.size()).as("different orders seen").isGreaterThan(60);
		assertThat(firstSeat).as("every player can end up in seat 1").hasSize(5);
	}

	@Test
	@DisplayName("R-SETUP-07 the same seed gives the same seating")
	void r_setup_07_sameSeedSameSeating() {
		assertThat(seatOrder(start(6, 42, Seating.RANDOM_START, 2))).isEqualTo(seatOrder(start(6, 42, Seating.RANDOM_START, 2)));
		assertThat(seatOrder(start(6, 42, Seating.RANDOM_START, 2))).isNotEqualTo(seatOrder(start(6, 43, Seating.RANDOM_START, 2)));
	}

	@Test
	@DisplayName("R-SETUP-07 with shuffled seats every player still gets 5 cards in slots 1 to 5 and all 52 cards are there")
	void r_setup_07_dealingIsUnaffected() {
		for (long seed = 1; seed <= 25; seed++) {
			Game game = start(2 + (int) (seed % 7), seed, Seating.RANDOM_START, 2);

			GameInvariants.assertAllFiftyTwoCardsAccounted(game);
			game.players().forEach(p -> assertThat(p.hand().slots()).extracting(Slot::index).containsExactly(1, 2, 3, 4, 5));
		}
	}

	/** A round that ends at once: peek, enough turns, then Cambio. Draw piles are random so a power may start; it is skipped. */
	private static void playRound(GameEngine engine, Game game) {
		engine.endPeek(game);
		int turns = game.settings().minCircles() * (int) game.remainingPlayers();
		for (int i = 0; i < turns; i++) {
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
		engine.apply(game, new CallCambio(game.currentPlayer().playerId()));
	}

	@Test
	@DisplayName("R-SETUP-07 random every round: the seats are drawn again each round and everyone hears the new order")
	void r_setup_07_randomEveryRound() {
		Game game = start(5, 7, Seating.RANDOM_EACH_ROUND, 6);
		GameEngine engine = GameFixture.engine(21);
		var orders = new HashSet<List<String>>();
		orders.add(seatOrder(game));

		for (int round = 2; round <= 6; round++) {
			playRound(engine, game);
			List<String> before = seatOrder(game);
			List<GameEvent> events = engine.startNextRound(game);
			orders.add(seatOrder(game));

			assertThat(events.get(0)).isEqualTo(new SeatsShuffled(seatOrder(game)));
			assertThat(events.get(1)).isInstanceOf(RoundStarted.class);
			assertThat(seatOrder(game)).containsExactlyInAnyOrderElementsOf(before);
			GameInvariants.assertAllFiftyTwoCardsAccounted(game);
		}
		assertThat(orders.size()).as("the order changed between rounds").isGreaterThan(2);
	}

	@Test
	@DisplayName("R-SETUP-07 the player who is next in line still starts the round, wherever the shuffle puts them")
	void r_setup_07_starterRotationSurvivesTheShuffle() {
		Game game = start(4, 3, Seating.RANDOM_EACH_ROUND, 5);
		GameEngine engine = GameFixture.engine(5);
		for (int round = 2; round <= 5; round++) {
			playRound(engine, game);
			int oldStarter = game.starterIndex();
			String expected = game.players().get((oldStarter + 1) % 4).playerId();

			engine.startNextRound(game);

			assertThat(game.currentPlayer().playerId()).isEqualTo(expected);
			assertThat(game.currentPlayer()).isSameAs(game.players().get(game.starterIndex()));
		}
	}

	@Test
	@DisplayName("R-SETUP-07 join order and random start do not move the seats between rounds")
	void r_setup_07_otherModesKeepTheSeatsBetweenRounds() {
		for (Seating seating : List.of(Seating.JOIN_ORDER, Seating.RANDOM_START)) {
			Game game = start(5, 9, seating, 3);
			GameEngine engine = GameFixture.engine(2);
			List<String> seats = seatOrder(game);
			playRound(engine, game);

			List<GameEvent> events = engine.startNextRound(game);

			assertThat(seatOrder(game)).as(seating.name()).isEqualTo(seats);
			assertThat(events).noneMatch(SeatsShuffled.class::isInstance);
		}
	}

	@Test
	@DisplayName("R-SETUP-07 the host can change the seating between rounds, and the next round uses it")
	void r_setup_07_settingChangedBetweenRounds() {
		Game game = start(5, 11, Seating.JOIN_ORDER, 3);
		GameEngine engine = GameFixture.engine(4);
		playRound(engine, game);

		List<GameEvent> events = engine.startNextRound(game, game.settings().withSeating(Seating.RANDOM_EACH_ROUND));

		assertThat(events.get(0)).isInstanceOf(SeatsShuffled.class);
		assertThat(game.settings().seating()).isEqualTo(Seating.RANDOM_EACH_ROUND);
	}

	@Test
	@DisplayName("R-SETUP-07 a player who left stays out of play when the seats are drawn again")
	void r_setup_07_leaversStayOut() {
		Game game = start(5, 13, Seating.RANDOM_EACH_ROUND, 4);
		GameEngine engine = GameFixture.engine(8);
		engine.playerLeft(game, "p3");
		playRound(engine, game);

		engine.startNextRound(game);

		assertThat(game.remainingPlayers()).isEqualTo(4);
		assertThat(game.currentPlayer().hasLeft()).isFalse();
		assertThat(game.players().stream().filter(p -> !p.hasLeft()).map(p -> p.hand().slots().size()).collect(Collectors.toSet())).containsExactly(5);
		GameInvariants.assertAllFiftyTwoCardsAccounted(game);
	}
}
