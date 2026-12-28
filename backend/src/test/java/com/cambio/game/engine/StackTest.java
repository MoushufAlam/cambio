package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.AceSwap;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SkipPower;
import com.cambio.game.engine.Command.Stack;
import com.cambio.game.engine.Command.SwapDrawn;
import com.cambio.game.engine.Command.TakeDiscard;
import com.cambio.game.engine.Command.UseAce;
import com.cambio.game.engine.Command.UseJack;
import com.cambio.game.engine.Command.UseKing;
import com.cambio.game.engine.Command.UseQueen;
import com.cambio.game.engine.GameEvent.CardStacked;
import com.cambio.game.engine.GameEvent.DrawPileReshuffled;
import com.cambio.game.engine.GameEvent.PenaltyCardDealt;
import com.cambio.game.engine.GameEvent.PenaltyPointsGiven;
import com.cambio.game.engine.GameEvent.PlayerReturned;
import com.cambio.game.engine.GameEvent.PowerStarted;
import com.cambio.game.engine.GameEvent.RoundEndedByEmptyHand;
import com.cambio.game.engine.GameEvent.StackWindowClosed;
import com.cambio.game.engine.GameEvent.StackWindowOpened;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.GameEvent.WrongStackRevealed;
import com.cambio.game.engine.IllegalCommandException.Reason;

class StackTest {

	// 3 players, p1 starts:
	//   p1: AS 5S 8S 2H 5H   p2: 3S 4S 9S 3H 6H   p3: 4C 7S 10S 4D 7H   discard starts 8H.
	private static final List<String> HANDS_AND_FLIP = List.of(
			"AS", "3S", "4C", "5S", "4S", "7S", "8S", "9S", "10S", "2H", "3H", "4D", "5H", "6H", "7H", "8H");

	private final GameEngine engine = GameFixture.engine(7);
	private Game game;

	/** "overrides" replace dealt cards by deal index (0 = p1 slot 1, 1 = p2 slot 1, 9 = p1 slot 4). */
	private void newGame(String topDraw, String... overrides) {
		List<String> codes = new ArrayList<>(HANDS_AND_FLIP);
		for (int i = 0; i < overrides.length; i += 2) {
			codes.set(Integer.parseInt(overrides[i]), overrides[i + 1]);
		}
		codes.addAll(Arrays.asList(topDraw, "9H", "10H", "3D", "2D"));
		game = GameFixture.withDeckStartingAt(3, 0, codes.toArray(new String[0]));
		engine.endPeek(game);
	}

	private List<GameEvent> act(Command command) {
		List<GameEvent> events = engine.apply(game, command);
		GameInvariants.assertCardsAccounted(game, 21);
		return events;
	}

	private List<GameEvent> p1DrawsAndThrows() {
		act(new DrawFromDeck("p1"));
		return act(new DiscardDrawn("p1"));
	}

	private List<GameEvent> stack(String playerId, int slot) {
		return act(new Stack(playerId, slot, game.stackWindow().id()));
	}

	private Slot slot(int player, int slot) {
		return game.players().get(player).hand().slot(slot);
	}

	private Card cardAt(int player, int slot) {
		return slot(player, slot).card().card();
	}

	private static Card card(String code) {
		return DeckBuilder.card(code);
	}

	private void assertRefused(Reason reason, Command command) {
		String before = GameInvariants.snapshot(game);
		assertThatThrownBy(() -> engine.apply(game, command)).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(reason));
		assertThat(GameInvariants.snapshot(game)).as("state after a refused command").isEqualTo(before);
	}

	// ---------- the window ----------

	@Test
	@DisplayName("R-STACK-01 a normal throw opens a window, and the next turn begins only after it closes")
	void r_stack_01_windowOpensAndHoldsTheNextTurn() {
		newGame("4H");

		List<GameEvent> events = p1DrawsAndThrows();

		long id = game.stackWindow().id();
		assertThat(events).contains(new StackWindowOpened(id, Rank.FOUR));
		assertThat(events.stream().anyMatch(TurnStarted.class::isInstance)).isFalse();
		assertRefused(Reason.WRONG_PHASE, new DrawFromDeck("p1"));
		assertRefused(Reason.NOT_A_PLAYER, new Stack("nobody", 1, id));
		assertThat(engine.closeStackWindow(game, id)).containsExactly(new StackWindowClosed(id), new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-STACK-07 an attempt on a closed or older window has no effect and no penalty")
	void r_stack_07_staleWindowIsIgnored() {
		newGame("4H");
		p1DrawsAndThrows();
		long old = game.stackWindow().id();
		engine.closeStackWindow(game, old);

		assertRefused(Reason.STALE_WINDOW, new Stack("p2", 2, old));

		act(new DrawFromDeck("p2"));
		act(new DiscardDrawn("p2"));
		assertThat(game.stackWindow().id()).isNotEqualTo(old);
		assertRefused(Reason.STALE_WINDOW, new Stack("p3", 1, old));
		assertThatThrownBy(() -> engine.closeStackWindow(game, old)).isInstanceOf(IllegalCommandException.class);
	}

	// ---------- correct stacks ----------

	@Test
	@DisplayName("R-STACK-04 correct stack: a 4H is thrown, p2 stacks the 4S from slot 2; slot 2 is empty and the 4S is the discard top")
	void r_stack_04_correctStackEmptiesTheSlot() {
		newGame("4H");
		p1DrawsAndThrows();
		CardInstance fourOfSpades = slot(1, 2).card();

		List<GameEvent> events = stack("p2", 2);

		assertThat(events).containsExactly(new CardStacked("p2", 2, fourOfSpades));
		assertThat(slot(1, 2).isOccupied()).isFalse();
		assertThat(game.players().get(1).hand().slots()).hasSize(5);
		assertThat(cardAt(1, 3)).as("other slots keep their number").isEqualTo(card("9S"));
		assertThat(game.discardTop().card()).isEqualTo(card("4S"));
	}

	@Test
	@DisplayName("R-POWER-06 a King stacked on a King gives no power")
	void r_power_06_stackedKingGivesNoPower() {
		newGame("KH", "1", "KS");
		p1DrawsAndThrows();

		// R-POWER-06: the King is thrown; during its stack time p2 stacks a King, and that one gives no power.
		List<GameEvent> events = stack("p2", 1);

		assertThat(events.stream().anyMatch(PowerStarted.class::isInstance)).isFalse();
		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		// The only power owed is still the thrower's; the stacked King brought none to p2.
		assertThat(game.pendingPower().playerId()).isEqualTo("p1");
	}

	@Test
	@DisplayName("R-STACK-01 the thrower may stack their own matching cards, several in one window (R-STACK-06)")
	void r_stack_06_throwerStacksTwoOwnCards() {
		newGame("5D");
		p1DrawsAndThrows();

		stack("p1", 2);
		stack("p1", 5);

		assertThat(slot(0, 2).isOccupied()).isFalse();
		assertThat(slot(0, 5).isOccupied()).isFalse();
		assertThat(game.discardTop().card()).isEqualTo(card("5H"));
	}

	@Test
	@DisplayName("R-STACK-06 two players stack in the same window and each card leaves its own slot")
	void r_stack_06_twoPlayersStack() {
		newGame("4H");
		p1DrawsAndThrows();
		long id = game.stackWindow().id();

		stack("p3", 4);
		stack("p2", 2);

		assertThat(slot(2, 4).isOccupied()).isFalse();
		assertThat(slot(1, 2).isOccupied()).isFalse();
		assertThat(game.stackWindow().id()).as("the window does not restart").isEqualTo(id);
	}

	@Test
	@DisplayName("R-STACK-03 a stack only ever touches the sender's own hand")
	void r_stack_03_onlyOwnCards() {
		newGame("4H");
		p1DrawsAndThrows();

		stack("p1", 2);   // p1 slot 2 is a 5S (wrong); p2 slot 2 is the matching 4S

		assertThat(cardAt(1, 2)).isEqualTo(card("4S"));
		assertThat(game.players().get(0).hand().slots()).hasSize(6);
		assertThat(game.players().get(1).hand().slots()).hasSize(5);
	}

	@Test
	@DisplayName("R-STACK-09 stacking the same slot twice: the second attempt fails cleanly without a penalty")
	void r_stack_09_secondAttemptOnSameSlotIsRefused() {
		newGame("4H");
		p1DrawsAndThrows();
		long id = game.stackWindow().id();
		stack("p2", 2);

		assertRefused(Reason.SLOT_EMPTY, new Stack("p2", 2, id));
		assertRefused(Reason.NO_SUCH_SLOT, new Stack("p2", 6, id));
	}

	// ---------- wrong stacks ----------

	@Test
	@DisplayName("R-STACK-05 wrong stack: the Ace stays in slot 1, everyone sees it, and a hidden penalty card becomes slot 6")
	void r_stack_05_wrongStackReturnsCardToSameSlot() {
		newGame("4H");
		p1DrawsAndThrows();
		CardInstance ace = slot(0, 1).card();

		List<GameEvent> events = stack("p1", 1);

		assertThat(events).containsExactly(new WrongStackRevealed("p1", 1, ace), new PenaltyCardDealt("p1", 6));
		assertThat(events).as("R-PEN-03: shown to everyone").allMatch(e -> e.visibleOnlyTo().isEmpty());
		assertThat(slot(0, 1).card()).isEqualTo(ace);
		assertThat(cardAt(0, 6)).isEqualTo(card("9H"));
		assertThat(events.toString()).as("R-PEN-01: the penalty card is not revealed").doesNotContain(slot(0, 6).card().id());
		assertThat(game.discardTop().card()).isEqualTo(card("4H"));
	}

	@Test
	@DisplayName("R-TURN-07 after slot 3's neighbour is stacked away, a penalty card is slot 6 and never fills the empty slot")
	void r_turn_07_penaltyNeverFillsAnEmptySlot() {
		newGame("5D");
		p1DrawsAndThrows();
		stack("p1", 2);

		stack("p1", 3);

		assertThat(slot(0, 2).isOccupied()).isFalse();
		assertThat(cardAt(0, 3)).isEqualTo(card("8S"));
		assertThat(slot(0, 6).isOccupied()).isTrue();
	}

	@Test
	@DisplayName("R-STACK-10 every wrong guess costs another penalty card")
	void r_stack_10_eachWrongGuessCostsACard() {
		newGame("4H");
		p1DrawsAndThrows();

		stack("p1", 1);
		stack("p1", 1);

		assertThat(game.players().get(0).hand().slots()).hasSize(7);
	}

	@Test
	@DisplayName("R-PEN-01 with an empty draw pile the discard pile is reshuffled to supply the penalty card")
	void r_pen_01_reshuffleSuppliesThePenalty() {
		game = GameFixture.withDeckStartingAt(2, 0, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS", "2D");
		engine.endPeek(game);
		engine.apply(game, new DrawFromDeck("p1"));
		// R-DECK-02: the swap puts a second card on the pile, so the empty draw pile is refilled at once.
		assertThat(engine.apply(game, new SwapDrawn("p1", 2))).contains(new DrawPileReshuffled(1));

		List<GameEvent> events = engine.apply(game, new Stack("p2", 1, game.stackWindow().id()));

		assertThat(events).contains(new PenaltyCardDealt("p2", 6));
		assertThat(cardAt(1, 6)).isEqualTo(card("JS"));
		assertThat(game.discardTop().card()).isEqualTo(card("3S"));
	}

	@Test
	@DisplayName("R-PEN-02 with no card available anywhere the player gets +50 points per undealt card")
	void r_pen_02_fallbackPointsWhenNoCardIsLeft() {
		game = GameFixture.withDeckStartingAt(2, 0, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS");
		engine.endPeek(game);
		engine.apply(game, new TakeDiscard("p1"));
		engine.apply(game, new SwapDrawn("p1", 2));
		long id = game.stackWindow().id();

		assertThat(engine.apply(game, new Stack("p2", 1, id))).contains(new PenaltyPointsGiven("p2", 50));
		engine.apply(game, new Stack("p2", 1, id));

		assertThat(game.players().get(1).penaltyPoints()).isEqualTo(100);
		assertThat(game.players().get(1).hand().slots()).hasSize(5);
	}

	// ---------- powers and stacking together ----------

	@Test
	@DisplayName("R-POWER-09 Queen story: the Queen shows that slot 4 is also a Queen, and it is stacked without a power")
	void r_power_09_queenShowsAQueenThenStackIt() {
		newGame("QH", "9", "QS");
		p1DrawsAndThrows();
		endStackTime();
		act(new UseQueen("p1", 4));

		List<GameEvent> events = stack("p1", 4);

		assertThat(events).singleElement().isInstanceOf(CardStacked.class);
		assertThat(slot(0, 4).isOccupied()).isFalse();
		assertThat(game.pendingPower()).isNull();
	}

	@Test
	@DisplayName("R-POWER-09 Ace story: view an opponent's Ace, swap it in, then stack it")
	void r_power_09_aceSwapsInAnAceThenStackIt() {
		newGame("AH", "0", "2S", "1", "AC");
		p1DrawsAndThrows();
		endStackTime();
		act(new UseAce("p1", "p2", 1));
		act(new AceSwap("p1", 4));

		stack("p1", 4);

		assertThat(slot(0, 4).isOccupied()).isFalse();
		assertThat(game.discardTop().card()).isEqualTo(card("AC"));
		assertThat(cardAt(1, 1)).isEqualTo(card("2H"));
	}

	// ---------- stack time first, then the power (R-STACK-08, D-055) ----------

	private List<GameEvent> endStackTime() {
		return engine.closeStackWindow(game, game.stackWindow().id());
	}

	@Test
	@DisplayName("R-STACK-08 a thrown Queen opens stack time first: others can stack and the power is locked")
	void r_stack_08_powerIsLockedDuringStackTime() {
		newGame("QH", "1", "QS");
		p1DrawsAndThrows();

		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		assertRefused(Reason.WRONG_PHASE, new UseQueen("p1", 1));
		assertRefused(Reason.WRONG_PHASE, new SkipPower("p1"));
		assertThat(stack("p2", 1)).singleElement().isInstanceOf(CardStacked.class);
	}

	@Test
	@DisplayName("R-STACK-08 when the stack time ends the power unlocks, the turn has not passed and stacking is closed")
	void r_stack_08_powerUnlocksAfterStackTime() {
		newGame("QH");
		p1DrawsAndThrows();
		long id = game.stackWindow().id();

		List<GameEvent> events = endStackTime();

		assertThat(events).containsExactly(new StackWindowClosed(id), new PowerStarted("p1", Rank.QUEEN));
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p1");
		assertRefused(Reason.STALE_WINDOW, new Stack("p2", 1, id));
	}

	// ---------- after the power (D-071): a second stack time only when a card you saw may now be yours to stack ----------

	@Test
	@DisplayName("R-STACK-08 after a Queen a second stack time runs: the card you just saw can be stacked")
	void r_stack_08_secondStackTimeAfterAQueen() {
		newGame("QH");
		p1DrawsAndThrows();
		long first = game.stackWindow().id();
		endStackTime();

		List<GameEvent> events = act(new UseQueen("p1", 1));

		long second = game.stackWindow().id();
		assertThat(second).isNotEqualTo(first);
		assertThat(game.stackWindow().stackable()).isTrue();
		assertThat(events).contains(new StackWindowOpened(second, Rank.QUEEN));
		assertThat(endStackTime()).containsExactly(new StackWindowClosed(second), new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-STACK-08 after an Ace swap a second stack time runs: the card you saw is now yours")
	void r_stack_08_secondStackTimeAfterAnAceSwap() {
		newGame("AH");
		p1DrawsAndThrows();
		endStackTime();
		act(new UseAce("p1", "p2", 1));

		act(new AceSwap("p1", 2));

		assertThat(game.stackWindow().stackable()).isTrue();
	}

	@Test
	@DisplayName("R-STACK-08 after a Jack there is look time only: the card stays visible and nobody can stack")
	void r_stack_08_jackGivesLookTimeWithoutStacking() {
		newGame("JH");
		p1DrawsAndThrows();
		endStackTime();

		List<GameEvent> events = act(new UseJack("p1", "p2", 1));

		long look = game.stackWindow().id();
		assertThat(game.stackWindow().stackable()).isFalse();
		assertThat(events).contains(new GameEvent.LookTimeStarted(look));
		assertThat(events.stream().anyMatch(StackWindowOpened.class::isInstance)).isFalse();
		assertRefused(Reason.WRONG_PHASE, new Stack("p2", 2, look));
		assertThat(endStackTime()).containsExactly(new StackWindowClosed(look), new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-STACK-08 after a King the next turn starts at once: nobody saw a card")
	void r_stack_08_kingPassesTheTurn() {
		newGame("KH");
		p1DrawsAndThrows();
		endStackTime();

		List<GameEvent> events = act(new UseKing("p1", 1, "p2", 1));

		assertThat(events).contains(new TurnStarted("p2"));
		assertThat(game.stackWindow()).isNull();
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
	}

	@Test
	@DisplayName("R-STACK-08 a power that is skipped or runs out shows no new card, so the next turn starts at once")
	void r_stack_08_skippedOrExpiredPowerPassesTheTurn() {
		newGame("QH");
		p1DrawsAndThrows();
		endStackTime();

		assertThat(act(new SkipPower("p1"))).contains(new TurnStarted("p2"));
		assertThat(game.stackWindow()).isNull();

		newGame("QH");
		p1DrawsAndThrows();
		endStackTime();
		assertThat(engine.expirePower(game)).contains(new TurnStarted("p2"));
	}

	@Test
	@DisplayName("R-STACK-08 a player who went away during the stack time gets no power and the turn passes")
	void r_stack_08_awayDuringStackTimeLosesThePower() {
		newGame("QH");
		p1DrawsAndThrows();
		engine.putAway(game, "p1");

		List<GameEvent> events = endStackTime();

		assertThat(events.stream().anyMatch(PowerStarted.class::isInstance)).isFalse();
		assertThat(game.pendingPower()).isNull();
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-STACK-08 a player who left during the stack time gets no power and the turn passes")
	void r_stack_08_leftDuringStackTimeLosesThePower() {
		newGame("JH");
		p1DrawsAndThrows();
		engine.playerLeft(game, "p1");

		List<GameEvent> events = endStackTime();

		assertThat(events.stream().anyMatch(PowerStarted.class::isInstance)).isFalse();
		assertThat(game.pendingPower()).isNull();
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-STACK-08 if a hand is emptied during the stack time the round ends and the power is never used")
	void r_stack_08_emptiedHandBeatsThePower() {
		newGame("QH", "1", "QS");
		for (int s : new int[] {2, 3, 4, 5}) {
			slot(1, s).clear();
		}
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		engine.apply(game, new Stack("p2", 1, game.stackWindow().id()));

		List<GameEvent> events = endStackTime();

		assertThat(events).contains(new RoundEndedByEmptyHand("p2"));
		assertThat(events.stream().anyMatch(PowerStarted.class::isInstance)).isFalse();
		assertThat(game.pendingPower()).isNull();
	}

	// ---------- empty hand, away ----------

	@Test
	@DisplayName("R-STACK-11 stacking the last card ends the round, but only after the window closes")
	void r_stack_11_emptyHandEndsRoundAfterWindow() {
		newGame("4H");
		for (int s : new int[] {1, 3, 4, 5}) {
			slot(1, s).clear();
		}
		engine.apply(game, new DrawFromDeck("p1"));
		engine.apply(game, new DiscardDrawn("p1"));
		long id = game.stackWindow().id();
		engine.apply(game, new Stack("p2", 2, id));
		assertThat(game.phase()).isEqualTo(Phase.STACK_WINDOW);
		engine.apply(game, new Stack("p3", 1, id));

		List<GameEvent> events = engine.closeStackWindow(game, id);

		assertThat(events).hasSize(3);
		assertThat(events.subList(0, 2)).containsExactly(new StackWindowClosed(id), new RoundEndedByEmptyHand("p2"));
		assertThat(events.get(2)).isInstanceOf(GameEvent.RoundScored.class);   // step 1.7: the round is scored too
		assertThat(game.phase()).isEqualTo(Phase.ROUND_OVER);
	}

	@Test
	@DisplayName("R-TURN-09 an away player who stacks is back in the game (OQ-17)")
	void r_turn_09_stackingBringsAnAwayPlayerBack() {
		newGame("4H");
		game.players().get(1).markAway();
		p1DrawsAndThrows();

		assertThat(stack("p2", 2)).contains(new PlayerReturned("p2"));
		assertThat(game.players().get(1).isAway()).isFalse();
	}
}
