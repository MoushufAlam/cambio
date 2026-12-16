package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.Stack;
import com.cambio.game.engine.Command.TakeDiscard;
import com.cambio.game.engine.GameEvent.GameEndedTooFewPlayers;
import com.cambio.game.engine.GameEvent.PlayerLeft;
import com.cambio.game.engine.GameEvent.TurnStarted;

/** R-ROOM-08: what happens to the cards and the turn when a player leaves for good. */
class PlayerLeftTest {

	private final GameEngine engine = GameFixture.engine(3);
	private Game game;

	// p1 starts. p1: 2S 5S 8S 2H 5H | p2: 3S 6S 9S 3H 6H | p3: 4S 7S 10S 4H 7H | discard 8H.
	private void newGame(String topDraw) {
		game = GameFixture.withDeckStartingAt(3, 0, "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "2H", "3H", "4H",
				"5H", "6H", "7H", "8H", topDraw, "9H", "10H");
	}

	private List<GameEvent> leave(String playerId) {
		List<GameEvent> events = engine.playerLeft(game, playerId);
		GameInvariants.assertCardsAccounted(game, 19);
		return events;
	}

	@Test
	@DisplayName("R-ROOM-08 the leaver's cards go under the draw pile, not on the discard pile, and no event shows them")
	void r_room_08_cardsGoUnderTheDrawPile() {
		newGame("7D");
		engine.endPeek(game);
		List<CardInstance> drawBefore = game.drawPile().cardsTopFirst();
		List<CardInstance> hand = new ArrayList<>(game.players().get(1).hand().slots().stream().map(Slot::card).toList());

		List<GameEvent> events = leave("p2");

		List<CardInstance> drawAfter = game.drawPile().cardsTopFirst();
		assertThat(drawAfter.subList(0, 3)).isEqualTo(drawBefore);
		assertThat(drawAfter.subList(3, 8)).containsExactlyInAnyOrderElementsOf(hand);
		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(events).containsExactly(new PlayerLeft("p2", 5));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p1");
	}

	@Test
	@DisplayName("R-ROOM-08 turns pass over the empty seat, and the leaver can do nothing more")
	void r_room_08_turnsSkipTheLeaver() {
		newGame("7D");
		engine.endPeek(game);
		leave("p2");
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		long id = game.stackWindow().id();

		assertThatThrownBy(() -> engine.apply(game, new Stack("p2", 1, id))).isInstanceOf(IllegalCommandException.class);
		assertThat(engine.closeStackWindow(game, id)).contains(new TurnStarted("p3"));
		assertThatThrownBy(() -> engine.playerReturned(game, "p2")).isInstanceOf(IllegalCommandException.class);
		assertThatThrownBy(() -> engine.playerLeft(game, "p2")).isInstanceOf(IllegalCommandException.class);
	}

	@Test
	@DisplayName("R-ROOM-08 leaving while holding a drawn card puts that card under the draw pile too, and the turn passes")
	void r_room_08_leavingWithADrawnCard() {
		newGame("7D");
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));

		assertThat(leave("p1")).containsExactly(new PlayerLeft("p1", 6), new TurnStarted("p2"));
		assertThat(game.isHoldingCard()).isFalse();
		assertThat(game.discardSize()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-ROOM-08 leaving while holding a taken discard puts that card back on the discard pile")
	void r_room_08_leavingWithATakenDiscard() {
		newGame("7D");
		engine.endPeek(game);
		engine.apply(game, new TakeDiscard("p1"));

		leave("p1");

		assertThat(game.discardTop().card()).isEqualTo(DeckBuilder.card("8H"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-ROOM-08 leaving in the middle of a power drops the power; the others still get the stack window")
	void r_room_08_leavingDuringAPower() {
		newGame("JS");
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: the power unlocks after the stack time
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);

		leave("p1");

		assertThat(game.pendingPower()).isNull();
		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		assertThat(engine.closeStackWindow(game, game.stackWindow().id())).contains(new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-ROOM-08 B-0001 the player whose slot an Ace just viewed leaves: the Ace power ends and the stack window opens")
	void r_room_08_b0001_viewedPlayerLeavesDuringAnAce() {
		newGame("AS");
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		engine.closeStackWindow(game, game.stackWindow().id());
		engine.apply(game, new Command.UseAce("p1", "p2", 1));

		List<GameEvent> events = leave("p2");

		assertThat(events).contains(new GameEvent.PowerSkipped("p1", Rank.ACE, GameEvent.PowerSkipReason.NO_TARGET));
		assertThat(game.pendingPower()).isNull();
		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		assertThat(engine.closeStackWindow(game, game.stackWindow().id())).contains(new TurnStarted("p3"));
	}

	@Test
	@DisplayName("R-ROOM-08 if the starter leaves during the peek, the next player starts")
	void r_room_08_starterLeavesDuringPeek() {
		newGame("7D");
		leave("p1");

		assertThat(engine.endPeek(game)).contains(new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-ROOM-08 B-0003 the game also ends when only one player is left between rounds")
	void r_room_08_b0003_lastButOneLeavesBetweenRounds() {
		newGame("7D");
		engine.endPeek(game);
		leave("p3");
		game.setPhase(Phase.ROUND_OVER);

		assertThat(leave("p1")).contains(new GameEndedTooFewPlayers());
		assertThat(game.phase()).isEqualTo(Phase.GAME_OVER);
	}

	@Test
	@DisplayName("R-ROOM-08 the game ends when only one player is left")
	void r_room_08_gameEndsWithOnePlayer() {
		newGame("7D");
		engine.endPeek(game);
		leave("p3");

		assertThat(leave("p1")).contains(new GameEndedTooFewPlayers());
		assertThat(game.phase()).isEqualTo(Phase.GAME_OVER);
	}
}
