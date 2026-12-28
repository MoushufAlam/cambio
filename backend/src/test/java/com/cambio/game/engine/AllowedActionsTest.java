package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.CallCambio;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.TakeDiscard;

/** Step 2.6: the view lists the commands a player may send now, so the page never decides legality (H3). */
class AllowedActionsTest {

	// 3 players, p1 starts. Draw pile top is 4H, discard starts 3H; no power card is on top.
	private static final String[] DECK = {
			"AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS", "QS", "KS", "AH", "2H", "3H",
			"4H", "5H", "6H", "7H", "8H", "9H", "10H", "2C"
	};

	private final ViewProjector views = new ViewProjector(new MutableClock(Instant.parse("2026-12-16T10:00:00Z")));
	private GameEngine engine;
	private Game game;

	@BeforeEach
	void start() {
		engine = GameFixture.engine(99);
		game = GameFixture.withDeckStartingAt(3, 0, DECK);
	}

	private List<String> actions(String player) {
		return views.viewFor(game, player, 1, List.of()).allowedActions();
	}

	@Test
	@DisplayName("R-PEEK-05 during the peek nobody can play a turn action")
	void r_peek_05_noTurnActionsDuringPeek() {
		assertThat(actions("p1")).containsExactly("STEP_AWAY");
		assertThat(actions("p2")).containsExactly("STEP_AWAY");
	}

	@Test
	@DisplayName("R-TURN-02 only the player on turn may draw or take the discard; Cambio waits for the first circle (R-CAMBIO-02)")
	void r_turn_02_turnStartActions() {
		engine.endPeek(game);
		assertThat(actions("p1")).containsExactly("DRAW_DECK", "TAKE_DISCARD", "SKIP_TURN", "STEP_AWAY");
		assertThat(actions("p2")).containsExactly("STEP_AWAY");
	}

	@Test
	@DisplayName("R-CAMBIO-01 Cambio appears once a full circle has been played")
	void r_cambio_01_cambioOnlyAfterACircle() {
		engine.endPeek(game);
		for (String p : List.of("p1", "p2", "p3")) {
			GameFixture.applyAndClose(engine, game, new DrawFromDeck(p));
			GameFixture.applyAndClose(engine, game, new DiscardDrawn(p));
		}
		assertThat(game.currentPlayer().playerId()).isEqualTo("p1");
		assertThat(actions("p1")).contains("CALL_CAMBIO");
		assertThat(actions("p2")).doesNotContain("CALL_CAMBIO");
	}

	@Test
	@DisplayName("R-TURN-03 a drawn card may be swapped or thrown; R-TURN-04 a taken discard may only be swapped")
	void r_turn_04_placementActions() {
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		assertThat(actions("p1")).containsExactly("SWAP", "DISCARD", "STEP_AWAY");
		assertThat(actions("p2")).containsExactly("STEP_AWAY");
	}

	@Test
	@DisplayName("R-TURN-04 after taking the discard there is no throw button")
	void r_turn_04_noThrowAfterTakingDiscard() {
		engine.endPeek(game);
		engine.apply(game, new TakeDiscard("p1"));
		assertThat(actions("p1")).containsExactly("SWAP", "SKIP_TURN", "STEP_AWAY");
	}

	@Test
	@DisplayName("R-TURN-02 others see a card taken from the discard pile, and never a drawn one")
	void r_turn_02_othersSeeOnlyATakenDiscard() {
		engine.endPeek(game);
		engine.apply(game, new TakeDiscard("p1"));
		assertThat(views.viewFor(game, "p2", 1, List.of()).heldCard().card().rank()).isEqualTo("THREE");

		start();
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		assertThat(views.viewFor(game, "p2", 1, List.of()).heldCard()).isNull();
		assertThat(views.viewFor(game, "p1", 1, List.of()).heldCard()).isNotNull();
	}

	@Test
	@DisplayName("R-STACK-01 everyone with a card can stack while the window is open")
	void r_stack_01_everyoneCanStackInTheWindow() {
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		assertThat(actions("p1")).contains("STACK");
		assertThat(actions("p3")).contains("STACK");
		assertThat(actions("p3")).doesNotContain("DRAW_DECK");
	}

	@Test
	@DisplayName("R-STACK-03 a player with no card left has nothing to stack")
	void r_stack_03_noStackWithAnEmptyHand() {
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		game.players().get(2).hand().slots().forEach(Slot::clear);
		assertThat(actions("p3")).doesNotContain("STACK");
		assertThat(actions("p2")).contains("STACK");
	}

	@Test
	@DisplayName("R-TURN-09 an away player is offered I'm back instead of Step away")
	void r_turn_09_awayPlayerSeesImBack() {
		engine.endPeek(game);
		engine.putAway(game, "p3");
		assertThat(actions("p3")).containsExactly("I_AM_BACK");
		assertThat(actions("p2")).contains("STEP_AWAY");
	}

	@Test
	@DisplayName("R-CAMBIO-01 the call is refused by the server too, not only hidden (the list is a hint)")
	void r_cambio_01_serverStillRefusesAnEarlyCall() {
		engine.endPeek(game);
		org.assertj.core.api.Assertions.assertThatThrownBy(() -> engine.apply(game, new CallCambio("p1")))
				.isInstanceOf(IllegalCommandException.class);
	}
}
