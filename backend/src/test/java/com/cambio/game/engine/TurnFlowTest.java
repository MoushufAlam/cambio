package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SwapDrawn;
import com.cambio.game.engine.Command.TakeDiscard;
import com.cambio.game.engine.GameEvent.DrawPileReshuffled;
import com.cambio.game.engine.GameEvent.DrawnCardRevealed;
import com.cambio.game.engine.GameEvent.HeldCardReleased;
import com.cambio.game.engine.GameEvent.PeekEnded;
import com.cambio.game.engine.GameEvent.PenaltyCardDealt;
import com.cambio.game.engine.GameEvent.PlayerMarkedAway;
import com.cambio.game.engine.GameEvent.PlayerReturned;
import com.cambio.game.engine.GameEvent.SkipReason;
import com.cambio.game.engine.GameEvent.TurnSkipped;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.IllegalCommandException.Reason;

class TurnFlowTest {

	// 3 players, p1 starts. Hands: p1 AS 4S 7S 10S KS | p2 2S 5S 8S JS AH | p3 3S 6S 9S QS 2H.
	// Discard starts 3H. Draw pile top first: 4H 5H 6H 7H 8H 9H 10H 2C.
	private static final String[] THREE_PLAYERS = {
			"AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS", "QS", "KS", "AH", "2H", "3H",
			"4H", "5H", "6H", "7H", "8H", "9H", "10H", "2C"
	};

	private GameEngine engine;
	private Game game;

	@BeforeEach
	void startThreePlayerGame() {
		engine = GameFixture.engine(99);
		game = GameFixture.withDeckStartingAt(3, 0, THREE_PLAYERS);
	}

	private void endPeek() {
		engine.endPeek(game);
	}

	private List<GameEvent> act(Command command) {
		List<GameEvent> events = GameFixture.applyAndClose(engine, game, command);
		GameInvariants.assertCardsAccounted(game, 24);
		return events;
	}

	private static Card card(String code) {
		return DeckBuilder.card(code);
	}

	private Card slotCard(int player, int slot) {
		return game.players().get(player).hand().slot(slot).card().card();
	}

	private void assertRefused(Reason reason, Runnable action) {
		String before = GameInvariants.snapshot(game);
		assertThatThrownBy(action::run).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(reason));
		assertThat(GameInvariants.snapshot(game)).as("state after a refused command").isEqualTo(before);
	}

	// ---------- peek ----------

	@Test
	@DisplayName("R-PEEK-05 no turn action is possible before the peek window has ended")
	void r_peek_05_noTurnBeforePeekEnds() {
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new DrawFromDeck("p1")));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new TakeDiscard("p1")));
		assertRefused(Reason.WRONG_PHASE, () -> engine.expireTurn(game));
	}

	@Test
	@DisplayName("R-PEEK-05 ending the peek starts the first turn, and it can only end once")
	void r_peek_05_endPeekStartsFirstTurn() {
		List<GameEvent> events = engine.endPeek(game);

		assertThat(events).containsExactly(new PeekEnded(), new TurnStarted("p1"));
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertRefused(Reason.WRONG_PHASE, () -> engine.endPeek(game));
	}

	// ---------- a normal turn ----------

	@Test
	@DisplayName("R-TURN-03 draw then swap: old card goes face up on the discard pile, new card sits in that slot, others unchanged")
	void r_turn_03_drawThenSwap() {
		endPeek();

		act(new DrawFromDeck("p1"));
		act(new SwapDrawn("p1", 3));

		assertThat(slotCard(0, 3)).isEqualTo(card("4H"));
		assertThat(game.discardTop().card()).isEqualTo(card("7S"));
		assertThat(slotCard(0, 1)).isEqualTo(card("AS"));
		assertThat(slotCard(0, 2)).isEqualTo(card("4S"));
		assertThat(slotCard(0, 4)).isEqualTo(card("10S"));
		assertThat(slotCard(0, 5)).isEqualTo(card("KS"));
		assertThat(game.isHoldingCard()).isFalse();
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
	}

	@Test
	@DisplayName("R-TURN-03 draw then throw: the drawn card goes face up on the discard pile and the hand is unchanged")
	void r_turn_03_drawThenThrow() {
		endPeek();

		act(new DrawFromDeck("p1"));
		act(new DiscardDrawn("p1"));

		assertThat(game.discardTop().card()).isEqualTo(card("4H"));
		assertThat(game.discardSize()).isEqualTo(2);
		assertThat(game.players().get(0).hand().slots()).allSatisfy(s -> assertThat(s.isOccupied()).isTrue());
		assertThat(slotCard(0, 1)).isEqualTo(card("AS"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-TURN-04 take the discard then swap: the taken card goes into the slot, the old card goes on the discard pile")
	void r_turn_04_takeDiscardThenSwap() {
		endPeek();

		act(new TakeDiscard("p1"));
		assertThat(game.discardSize()).isZero();
		act(new SwapDrawn("p1", 2));   // slot 2 holds a 4S; slot 1 holds an Ace, which would start a power (step 1.5)

		assertThat(slotCard(0, 2)).isEqualTo(card("3H"));
		assertThat(game.discardTop().card()).isEqualTo(card("4S"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-TURN-04 a card taken from the discard pile cannot be thrown back, only swapped in")
	void r_turn_04_takenDiscardCannotBeThrown() {
		endPeek();
		act(new TakeDiscard("p1"));

		assertRefused(Reason.CANNOT_THROW_TAKEN_DISCARD, () -> engine.apply(game, new DiscardDrawn("p1")));

		act(new SwapDrawn("p1", 2));
		assertThat(slotCard(0, 2)).isEqualTo(card("3H"));
	}

	@Test
	@DisplayName("R-TURN-02 a player takes only one card per turn")
	void r_turn_02_cannotTakeTwice() {
		endPeek();
		act(new DrawFromDeck("p1"));

		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new DrawFromDeck("p1")));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new TakeDiscard("p1")));
	}

	@Test
	@DisplayName("R-TURN-01 a player must take a card before swapping or throwing")
	void r_turn_01_cannotPlaceWithoutTaking() {
		endPeek();

		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new SwapDrawn("p1", 1)));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new DiscardDrawn("p1")));
	}

	@Test
	@DisplayName("R-SEC-03 only the player whose turn it is can act; strangers are refused")
	void r_sec_03_outOfTurnIsRefused() {
		endPeek();

		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new DrawFromDeck("p2")));
		assertRefused(Reason.NOT_A_PLAYER, () -> engine.apply(game, new DrawFromDeck("nobody")));
		act(new DrawFromDeck("p1"));
		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new SwapDrawn("p2", 1)));
		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new DiscardDrawn("p3")));
	}

	@Test
	@DisplayName("R-TURN-08 a card cannot be swapped into an empty slot or a slot that does not exist")
	void r_turn_08_noSwapIntoEmptyOrMissingSlot() {
		endPeek();
		game.players().get(0).hand().slot(2).clear();      // stands in for a stacked card (step 1.6)
		engine.apply(game, new DrawFromDeck("p1"));          // not act(): the cleared card is gone, so 23 cards remain

		assertRefused(Reason.SLOT_EMPTY, () -> engine.apply(game, new SwapDrawn("p1", 2)));
		assertRefused(Reason.NO_SUCH_SLOT, () -> engine.apply(game, new SwapDrawn("p1", 0)));
		assertRefused(Reason.NO_SUCH_SLOT, () -> engine.apply(game, new SwapDrawn("p1", 6)));
	}

	@Test
	@DisplayName("R-SETUP-06 turns pass clockwise by seat and wrap round to the first player")
	void r_setup_06_turnPassesClockwiseAndWraps() {
		endPeek();
		String[] order = {"p1", "p2", "p3", "p1", "p2"};

		for (String expected : order) {
			assertThat(game.currentPlayer().playerId()).isEqualTo(expected);
			act(new DrawFromDeck(expected));
			act(new DiscardDrawn(expected));
		}
		assertThat(game.currentPlayer().playerId()).isEqualTo("p3");
	}

	// ---------- hidden information ----------

	@Test
	@DisplayName("R-SEC-02 the drawn card is shown only to the drawer; no public event carries it")
	void r_sec_02_drawnCardIsPrivate() {
		endPeek();

		List<GameEvent> events = act(new DrawFromDeck("p1"));

		String drawnId = events.stream().filter(DrawnCardRevealed.class::isInstance)
				.map(e -> ((DrawnCardRevealed) e).card().id()).findFirst().orElseThrow();
		List<GameEvent> publicEvents = events.stream().filter(e -> e.visibleOnlyTo().isEmpty()).toList();
		assertThat(events.stream().filter(e -> e.visibleOnlyTo().isPresent()))
				.singleElement().satisfies(e -> assertThat(e.visibleOnlyTo()).contains("p1"));
		assertThat(publicEvents.toString()).doesNotContain(drawnId);
	}

	@Test
	@DisplayName("R-TURN-05 a swapped-in card stays face down: no event shows it")
	void r_turn_05_swappedInCardIsNotRevealed() {
		endPeek();
		act(new DrawFromDeck("p1"));
		String newCardId = game.heldCard().id();

		List<GameEvent> events = act(new SwapDrawn("p1", 4));

		assertThat(events.toString()).doesNotContain(newCardId);
	}

	// ---------- draw pile ----------

	@Test
	@DisplayName("R-DECK-02 the draw pile is refilled the moment its last card is drawn, not on the next draw")
	void r_deck_02_refillsTheMomentItEmpties() {
		// 2 players: 10 dealt, JS flipped, 2 cards (QS, KS) left in the draw pile.
		engine = GameFixture.engine(5);
		game = GameFixture.withDeckStartingAt(2, 0, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS",
				"QS", "KS");
		endPeek();
		engine.apply(game, new DrawFromDeck("p1"));
		GameFixture.applyAndClose(engine, game, new SwapDrawn("p1", 2));   // discard: JS, 3S

		List<GameEvent> events = engine.apply(game, new DrawFromDeck("p2"));   // the last card

		assertThat(events).contains(new DrawPileReshuffled(1));
		assertThat(game.drawPile().size()).isEqualTo(1);
		assertThat(game.discardSize()).as("only the top card stays").isEqualTo(1);
		assertThat(game.discardTop().card()).isEqualTo(card("3S"));
		assertThat(game.heldCard().card()).isEqualTo(card("KS"));
	}

	@Test
	@DisplayName("R-DECK-02 an empty draw pile with nothing under the discard top is refilled as soon as a card lands there")
	void r_deck_02_refillsAsSoonAsThereIsSomethingAgain() {
		// Exactly 10 dealt and 1 flipped: the draw pile starts empty. p1 slot 2 is the 3S, p2 slot 1 the 3H.
		game = GameFixture.withDeckStartingAt(2, 0, "AS", "3H", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS");
		endPeek();
		engine.apply(game, new TakeDiscard("p1"));
		List<GameEvent> swapped = engine.apply(game, new SwapDrawn("p1", 2));   // 3S onto the pile: one card only
		assertThat(swapped.stream().anyMatch(DrawPileReshuffled.class::isInstance)).isFalse();
		assertThat(game.drawPile().isEmpty()).isTrue();

		List<GameEvent> stacked = engine.apply(game, new Command.Stack("p2", 1, game.stackWindow().id()));

		assertThat(stacked).contains(new DrawPileReshuffled(1));
		assertThat(game.drawPile().size()).isEqualTo(1);
		assertThat(game.discardSize()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-DECK-03 with nothing to reshuffle, drawing is unavailable but taking the discard still works")
	void r_deck_03_drawUnavailableButDiscardTakeWorks() {
		// 2 players, exactly 10 dealt + 1 flipped: the draw pile starts empty and the discard has only its top.
		game = GameFixture.withDeckStartingAt(2, 0, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS");
		endPeek();

		assertRefused(Reason.DECK_EMPTY, () -> engine.apply(game, new DrawFromDeck("p1")));

		engine.apply(game, new TakeDiscard("p1"));
		assertThat(game.heldCard().card()).isEqualTo(card("JS"));
	}

	// ---------- timeouts ----------

	@Test
	@DisplayName("R-TURN-09 a turn timeout skips the turn, costs a penalty card and counts a skip")
	void r_turn_09_timeoutSkipsTurn() {
		endPeek();

		List<GameEvent> events = engine.expireTurn(game);

		assertThat(events).containsExactly(new TurnSkipped("p1", SkipReason.TIMEOUT), new PenaltyCardDealt("p1", 6),
				new TurnStarted("p2"));
		assertThat(slotCard(0, 6)).isEqualTo(card("4H"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		assertThat(game.players().get(0).consecutiveSkips()).isEqualTo(1);
		assertThat(game.players().get(0).isAway()).isFalse();
	}

	@Test
	@DisplayName("R-TURN-09 playing a turn normally resets the skip count")
	void r_turn_09_normalTurnResetsSkips() {
		endPeek();
		engine.expireTurn(game);                       // p1 skipped, now p2
		act(new DrawFromDeck("p2"));
		act(new DiscardDrawn("p2"));
		act(new DrawFromDeck("p3"));
		act(new DiscardDrawn("p3"));
		assertThat(game.players().get(0).consecutiveSkips()).isEqualTo(1);

		act(new DrawFromDeck("p1"));
		act(new DiscardDrawn("p1"));

		assertThat(game.players().get(0).consecutiveSkips()).isZero();
	}

	@Test
	@DisplayName("R-TURN-09 three skips in a row mark the player away; their turns are then skipped automatically")
	void r_turn_09_threeSkipsMarkAway() {
		endPeek();
		for (int i = 0; i < 3; i++) {
			assertThat(game.currentPlayer().playerId()).isEqualTo("p1");
			List<GameEvent> events = engine.expireTurn(game);
			assertThat(events.contains(new PlayerMarkedAway("p1"))).isEqualTo(i == 2);
			act(new DrawFromDeck("p2"));
			act(new DiscardDrawn("p2"));
			act(new DrawFromDeck("p3"));
			if (i < 2) {
				act(new DiscardDrawn("p3"));
			}
		}
		assertThat(game.players().get(0).isAway()).isTrue();
		assertThat(game.players().get(0).hand().slots()).as("one penalty card per timeout").hasSize(8);

		List<GameEvent> events = act(new DiscardDrawn("p3"));

		assertThat(events.subList(events.size() - 2, events.size())).containsExactly(
				new TurnSkipped("p1", SkipReason.AWAY), new TurnStarted("p2"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		assertThat(game.players().get(0).hand().slots()).as("automatic skips cost nothing").hasSize(8);
	}

	@Test
	@DisplayName("R-ROOM-09 the host puts the current player away: the turn passes, their held card is discarded, no penalty card")
	void r_room_09_hostPutsCurrentPlayerAway() {
		endPeek();
		act(new DrawFromDeck("p1"));

		List<GameEvent> events = engine.putAway(game, "p1");

		assertThat(events).containsExactly(new PlayerMarkedAway("p1"), new HeldCardReleased("p1", game.discardTop()),
				new TurnSkipped("p1", SkipReason.AWAY), new TurnStarted("p2"));
		assertThat(game.players().get(0).hand().slots()).hasSize(5);
		assertThat(engine.putAway(game, "p1")).as("already away").isEmpty();
		GameInvariants.assertCardsAccounted(game, 24);
	}

	@Test
	@DisplayName("R-ROOM-09 putting a waiting player away does not touch the running turn")
	void r_room_09_hostPutsWaitingPlayerAway() {
		endPeek();

		assertThat(engine.putAway(game, "p2")).containsExactly(new PlayerMarkedAway("p2"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p1");
		act(new DrawFromDeck("p1"));
		act(new DiscardDrawn("p1"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p3");
	}

	@Test
	@DisplayName("R-TURN-09 if the starter is away when the peek ends, their turn is skipped at once")
	void r_turn_09_awayStarterIsSkipped() {
		game.players().get(0).markAway();

		assertThat(engine.endPeek(game)).containsExactly(new PeekEnded(), new TurnSkipped("p1", SkipReason.AWAY), new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-TURN-09 an away player who comes back has their turns counted again")
	void r_turn_09_awayPlayerCanReturn() {
		endPeek();
		game.players().get(0).markAway();

		List<GameEvent> events = engine.playerReturned(game, "p1");

		assertThat(events).containsExactly(new PlayerReturned("p1"));
		assertThat(game.players().get(0).isAway()).isFalse();
		assertThat(game.players().get(0).consecutiveSkips()).isZero();
		assertThatThrownBy(() -> engine.playerReturned(game, "nobody")).isInstanceOf(IllegalCommandException.class);
	}

	@Test
	@DisplayName("R-TURN-09 a timeout while holding a drawn card puts it face up on the discard pile (OQ-16)")
	void r_turn_09_timeoutWhileHoldingDrawnCard() {
		endPeek();
		act(new DrawFromDeck("p1"));

		List<GameEvent> events = engine.expireTurn(game);

		assertThat(events).contains(new HeldCardReleased("p1", game.discardTop()));
		assertThat(game.discardTop().card()).isEqualTo(card("4H"));
		assertThat(game.isHoldingCard()).isFalse();
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		GameInvariants.assertCardsAccounted(game, 24);
	}

	@Test
	@DisplayName("R-TURN-09 a timeout while holding a taken discard puts that card back on the discard pile (OQ-16)")
	void r_turn_09_timeoutWhileHoldingTakenDiscard() {
		endPeek();
		act(new TakeDiscard("p1"));

		engine.expireTurn(game);

		assertThat(game.discardTop().card()).isEqualTo(card("3H"));
		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(game.isHoldingCard()).isFalse();
		GameInvariants.assertCardsAccounted(game, 24);
	}

	// ---------- skipping a turn (D-072) ----------

	@Test
	@DisplayName("R-TURN-10 a player may skip the turn: nothing moves, there is no penalty and no stack time")
	void r_turn_10_skipAtTheStartOfATurn() {
		endPeek();

		List<GameEvent> events = engine.apply(game, new Command.PassTurn("p1"));

		assertThat(events).containsExactly(new GameEvent.TurnPassed("p1"), new GameEvent.TurnStarted("p2"));
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertThat(game.stackWindow()).isNull();
		assertThat(game.players().get(0).hand().slots()).hasSize(5);
		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(game.turnsPlayed()).as("a skipped turn still counts towards the circle").isEqualTo(1);
	}

	@Test
	@DisplayName("R-TURN-04 a card taken from the discard pile by mistake can be put back, which ends the turn without any power")
	void r_turn_04_putBackTakenDiscard() {
		endPeek();
		engine.apply(game, new TakeDiscard("p1"));
		CardInstance taken = game.heldCard();

		List<GameEvent> events = engine.apply(game, new Command.PassTurn("p1"));

		assertThat(game.discardTop()).isEqualTo(taken);
		assertThat(game.isHoldingCard()).isFalse();
		assertThat(game.stackWindow()).isNull();
		assertThat(game.pendingPower()).isNull();
		assertThat(events).containsExactly(new GameEvent.HeldCardReleased("p1", taken), new GameEvent.TurnPassed("p1"),
				new GameEvent.TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-TURN-10 a card drawn from the draw pile cannot be skipped away: it is swapped in or thrown")
	void r_turn_10_noSkipWithADrawnCard() {
		endPeek();
		engine.apply(game, new DrawFromDeck("p1"));

		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new Command.PassTurn("p1")));
	}

	@Test
	@DisplayName("R-TURN-10 only the player whose turn it is can skip it")
	void r_turn_10_onlyOnYourOwnTurn() {
		endPeek();

		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new Command.PassTurn("p2")));
	}

}
