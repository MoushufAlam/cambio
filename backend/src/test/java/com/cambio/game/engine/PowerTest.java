package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.AceSwap;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SkipPower;
import com.cambio.game.engine.Command.SwapDrawn;
import com.cambio.game.engine.Command.TakeDiscard;
import com.cambio.game.engine.Command.UseAce;
import com.cambio.game.engine.Command.UseJack;
import com.cambio.game.engine.Command.UseKing;
import com.cambio.game.engine.Command.UseQueen;
import com.cambio.game.engine.GameEvent.PowerSkipReason;
import com.cambio.game.engine.GameEvent.PowerSkipped;
import com.cambio.game.engine.GameEvent.PowerStarted;
import com.cambio.game.engine.GameEvent.SlotLookedAt;
import com.cambio.game.engine.GameEvent.SlotViewed;
import com.cambio.game.engine.GameEvent.SlotsSwapped;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.IllegalCommandException.Reason;

class PowerTest {

	// 3 players, p1 starts, no power cards in any hand:
	//   p1: 2S 5S 8S 2H 5H   p2: 3S 6S 9S 3H 6H   p3: 4S 7S 10S 4H 7H   discard starts 8H.
	private static final List<String> HANDS_AND_FLIP = List.of(
			"2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "2H", "3H", "4H", "5H", "6H", "7H", "8H");
	private static final int TOTAL = 21;

	private GameEngine engine;
	private Game game;

	/** Builds a game where the first draw is topDraw; "overrides" replace dealt cards by index (0 = p1 slot 1). */
	private void newGame(String topDraw, String... slotOverrides) {
		List<String> codes = new ArrayList<>(HANDS_AND_FLIP);
		for (int i = 0; i < slotOverrides.length; i += 2) {
			codes.set(Integer.parseInt(slotOverrides[i]), slotOverrides[i + 1]);
		}
		codes.addAll(Arrays.asList(topDraw, "9H", "10H", "3D", "4D"));
		engine = GameFixture.engine(7);
		game = GameFixture.withDeckStartingAt(3, 0, codes.toArray(new String[0]));
		engine.endPeek(game);
	}

	private List<GameEvent> act(Command command) {
		List<GameEvent> events = GameFixture.applyAndClose(engine, game, command);
		GameInvariants.assertCardsAccounted(game, TOTAL);
		return events;
	}

	/** p1 draws the top card and throws it, which starts its power. */
	private List<GameEvent> p1DrawsAndThrows() {
		act(new DrawFromDeck("p1"));
		return act(new DiscardDrawn("p1"));
	}

	private Card slot(int player, int slot) {
		return game.players().get(player).hand().slot(slot).card().card();
	}

	private static Card card(String code) {
		return DeckBuilder.card(code);
	}

	private String idAt(int player, int slot) {
		return game.players().get(player).hand().slot(slot).card().id();
	}

	private void assertRefused(Reason reason, Runnable action) {
		String before = GameInvariants.snapshot(game);
		assertThatThrownBy(action::run).isInstanceOfSatisfying(IllegalCommandException.class,
				e -> assertThat(e.reason()).isEqualTo(reason));
		assertThat(GameInvariants.snapshot(game)).as("state after a refused command").isEqualTo(before);
	}

	private static List<GameEvent> publicEvents(List<GameEvent> events) {
		return events.stream().filter(e -> e.visibleOnlyTo().isEmpty()).toList();
	}

	// ---------- Queen ----------

	@Test
	@DisplayName("R-POWER-03 Queen: throw a drawn Queen, view own slot 3, only the thrower gets the value")
	void r_power_03_queenViewsOwnSlotPrivately() {
		newGame("QS");
		List<GameEvent> thrown = p1DrawsAndThrows();
		assertThat(thrown).contains(new PowerStarted("p1", Rank.QUEEN));
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);
		String viewedId = idAt(0, 3);

		List<GameEvent> events = act(new UseQueen("p1", 3));

		assertThat(events).contains(new SlotViewed("p1", "p1", 3, game.players().get(0).hand().slot(3).card()));
		assertThat(events.stream().filter(e -> e.visibleOnlyTo().isPresent()))
				.singleElement().satisfies(e -> assertThat(e.visibleOnlyTo()).contains("p1"));
		assertThat(publicEvents(events).toString()).doesNotContain(viewedId);
		assertThat(publicEvents(events)).contains(new SlotLookedAt("p1", "p1", 3));
		assertThat(slot(0, 3)).isEqualTo(card("8S"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
	}

	// ---------- Jack ----------

	@Test
	@DisplayName("R-POWER-04 Jack: view an opponent's slot 2, only the thrower gets the value")
	void r_power_04_jackViewsOpponentSlotPrivately() {
		newGame("JS");
		p1DrawsAndThrows();
		String viewedId = idAt(1, 2);

		List<GameEvent> events = act(new UseJack("p1", "p2", 2));

		assertThat(events).contains(new SlotViewed("p1", "p2", 2, game.players().get(1).hand().slot(2).card()));
		assertThat(events.stream().filter(e -> e.visibleOnlyTo().isPresent()))
				.singleElement().satisfies(e -> assertThat(e.visibleOnlyTo()).contains("p1"));
		assertThat(publicEvents(events).toString()).doesNotContain(viewedId);
		assertThat(slot(1, 2)).isEqualTo(card("6S"));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-04 Jack cannot target yourself, an unknown player or an empty slot")
	void r_power_04_jackNeedsAValidOpponentSlot() {
		newGame("JS");
		p1DrawsAndThrows();
		game.players().get(1).hand().slot(3).clear();   // stands in for a stacked card (step 1.6)

		assertRefused(Reason.INVALID_TARGET, () -> engine.apply(game, new UseJack("p1", "p1", 1)));
		assertRefused(Reason.INVALID_TARGET, () -> engine.apply(game, new UseJack("p1", "nobody", 1)));
		assertRefused(Reason.SLOT_EMPTY, () -> engine.apply(game, new UseJack("p1", "p2", 3)));
		assertRefused(Reason.NO_SUCH_SLOT, () -> engine.apply(game, new UseJack("p1", "p2", 9)));
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);
	}

	// ---------- Ace ----------

	@Test
	@DisplayName("R-POWER-01 Ace: view opponent slot 2, swap it with own slot 4, both face down, public event says the slots swapped")
	void r_power_01_aceViewThenSwap() {
		newGame("AS");
		p1DrawsAndThrows();
		String theirId = idAt(1, 2);
		String ownId = idAt(0, 4);

		List<GameEvent> viewEvents = act(new UseAce("p1", "p2", 2));
		assertThat(viewEvents).contains(new SlotViewed("p1", "p2", 2, game.players().get(1).hand().slot(2).card()));
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p1");

		List<GameEvent> swapEvents = act(new AceSwap("p1", 4));

		assertThat(swapEvents).contains(new SlotsSwapped("p1", 4, "p2", 2));
		assertThat(slot(0, 4)).isEqualTo(card("6S"));
		assertThat(slot(1, 2)).isEqualTo(card("2H"));
		assertThat(swapEvents.toString()).doesNotContain(theirId).doesNotContain(ownId);
		assertThat(swapEvents.stream().anyMatch(e -> e.visibleOnlyTo().isPresent())).isFalse();
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-01 Ace: view an opponent's slot, then choose not to swap; nothing moves")
	void r_power_01_aceViewThenSkipSwap() {
		newGame("AS");
		p1DrawsAndThrows();
		act(new UseAce("p1", "p3", 5));
		String before = handsOnly();

		List<GameEvent> events = act(new SkipPower("p1"));

		assertThat(events).contains(new PowerSkipped("p1", Rank.ACE, PowerSkipReason.SKIPPED));
		assertThat(handsOnly()).isEqualTo(before);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-01 Ace: you cannot swap before viewing, or view twice")
	void r_power_01_aceStepsHaveAnOrder() {
		newGame("AS");
		p1DrawsAndThrows();

		assertRefused(Reason.WRONG_POWER, () -> engine.apply(game, new AceSwap("p1", 1)));
		act(new UseAce("p1", "p2", 1));
		assertRefused(Reason.WRONG_POWER, () -> engine.apply(game, new UseAce("p1", "p3", 1)));
	}

	// ---------- King ----------

	@Test
	@DisplayName("R-POWER-02 King: blind swap own slot 1 with opponent slot 5, nobody sees any value")
	void r_power_02_kingBlindSwap() {
		newGame("KS");
		p1DrawsAndThrows();
		String ownId = idAt(0, 1);
		String theirId = idAt(2, 5);

		List<GameEvent> events = act(new UseKing("p1", 1, "p3", 5));

		assertThat(events).contains(new SlotsSwapped("p1", 1, "p3", 5));
		assertThat(slot(0, 1)).isEqualTo(card("7H"));
		assertThat(slot(2, 5)).isEqualTo(card("2S"));
		assertThat(events.toString()).doesNotContain(ownId).doesNotContain(theirId);
		assertThat(events.stream().anyMatch(e -> e.visibleOnlyTo().isPresent())).isFalse();
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-02 King can only swap your own card with an opponent's, never with yourself (OQ-06)")
	void r_power_02_kingNeedsAnOpponent() {
		newGame("KS");
		p1DrawsAndThrows();

		assertRefused(Reason.INVALID_TARGET, () -> engine.apply(game, new UseKing("p1", 1, "p1", 2)));
		assertRefused(Reason.NO_SUCH_SLOT, () -> engine.apply(game, new UseKing("p1", 7, "p2", 1)));
	}

	// ---------- when a power starts (R-TURN-06) ----------

	@Test
	@DisplayName("R-TURN-06 power from a swapped-out card: draw a 7, swap it over a Jack, the Jack goes to the discard pile and its power starts")
	void r_turn_06_swappedOutJackStartsItsPower() {
		newGame("7D", "0", "JS");
		act(new DrawFromDeck("p1"));

		List<GameEvent> events = act(new SwapDrawn("p1", 1));

		assertThat(game.discardTop().card()).isEqualTo(card("JS"));
		assertThat(events).contains(new PowerStarted("p1", Rank.JACK));
		assertThat(game.phase()).isEqualTo(Phase.AWAITING_POWER);
		act(new UseJack("p1", "p2", 1));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-TURN-06 power from a swapped-out card taken from the discard pile: the old card is a Queen and its power starts")
	void r_turn_06_swappedOutQueenAfterTakingDiscard() {
		newGame("7D", "0", "QS");
		act(new TakeDiscard("p1"));

		List<GameEvent> events = act(new SwapDrawn("p1", 1));

		assertThat(game.discardTop().card()).isEqualTo(card("QS"));
		assertThat(events).contains(new PowerStarted("p1", Rank.QUEEN));
		assertThat(slot(0, 1)).isEqualTo(card("8H"));
	}

	@Test
	@DisplayName("R-TURN-06 a thrown card that is not an Ace, Jack, Queen or King starts no power")
	void r_turn_06_plainCardStartsNoPower() {
		newGame("7D");

		List<GameEvent> events = p1DrawsAndThrows();

		assertThat(events.stream().anyMatch(e -> e instanceof PowerStarted)).isFalse();
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertThat(game.pendingPower()).isNull();
	}

	// ---------- skipping, timeout, blocking ----------

	@Test
	@DisplayName("R-POWER-03 a player may skip a power (OQ-08); the turn then passes")
	void r_power_03_playerMaySkipThePower() {
		newGame("QS");
		p1DrawsAndThrows();

		List<GameEvent> events = act(new SkipPower("p1"));

		assertThat(events).contains(new PowerSkipped("p1", Rank.QUEEN, PowerSkipReason.SKIPPED), new TurnStarted("p2"));
		assertThat(game.pendingPower()).isNull();
	}

	@Test
	@DisplayName("R-POWER-05 when the power time runs out it counts as a skip, not as a skipped turn")
	void r_power_05_powerTimeoutCountsAsSkip() {
		newGame("QS");
		p1DrawsAndThrows();

		List<GameEvent> events = new ArrayList<>(engine.expirePower(game));
		events.addAll(engine.closeStackWindow(game, game.stackWindow().id()));

		assertThat(events).contains(new PowerSkipped("p1", Rank.QUEEN, PowerSkipReason.EXPIRED), new TurnStarted("p2"));
		assertThat(game.players().get(0).consecutiveSkips()).isZero();
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertRefused(Reason.WRONG_PHASE, () -> engine.expirePower(game));
	}

	@Test
	@DisplayName("R-POWER-08 with no valid opponent card the Jack power is skipped automatically")
	void r_power_08_noTargetSkipsAutomatically() {
		newGame("JS");
		for (int p = 1; p <= 2; p++) {
			for (Slot s : game.players().get(p).hand().slots()) {
				s.clear();   // stands in for opponents who stacked every card away (step 1.6)
			}
		}
		engine.apply(game, new DrawFromDeck("p1"));

		List<GameEvent> events = GameFixture.applyAndClose(engine, game, new DiscardDrawn("p1"));

		assertThat(events).contains(new PowerSkipped("p1", Rank.JACK, PowerSkipReason.NO_TARGET));
		assertThat(game.pendingPower()).isNull();
		assertThat(game.phase()).isEqualTo(Phase.TURN_START);
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-08 with no card of your own the Queen power is skipped automatically")
	void r_power_08_queenWithNoOwnCardSkips() {
		newGame("QS");
		engine.apply(game, new DrawFromDeck("p1"));
		game.players().get(0).hand().slots().forEach(Slot::clear);

		List<GameEvent> events = GameFixture.applyAndClose(engine, game, new DiscardDrawn("p1"));

		assertThat(events).contains(new PowerSkipped("p1", Rank.QUEEN, PowerSkipReason.NO_TARGET));
		assertThat(game.currentPlayer().playerId()).isEqualTo("p2");
	}

	@Test
	@DisplayName("R-POWER-01 a power blocks every other action until it is resolved")
	void r_power_01_powerBlocksOtherActions() {
		newGame("QS");
		p1DrawsAndThrows();

		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new DrawFromDeck("p1")));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new TakeDiscard("p1")));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new SwapDrawn("p1", 1)));
		assertRefused(Reason.WRONG_PHASE, () -> engine.expireTurn(game));
		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new UseQueen("p2", 1)));
		assertRefused(Reason.NOT_YOUR_TURN, () -> engine.apply(game, new SkipPower("p3")));
		assertRefused(Reason.WRONG_POWER, () -> engine.apply(game, new UseJack("p1", "p2", 1)));
		assertRefused(Reason.WRONG_POWER, () -> engine.apply(game, new UseKing("p1", 1, "p2", 1)));
		assertRefused(Reason.NO_SUCH_SLOT, () -> engine.apply(game, new UseQueen("p1", 0)));
	}

	@Test
	@DisplayName("R-POWER-01 a power command with no power waiting is refused")
	void r_power_01_noPowerWaiting() {
		newGame("7D");

		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new UseQueen("p1", 1)));
		assertRefused(Reason.WRONG_PHASE, () -> engine.apply(game, new SkipPower("p1")));
	}

	/** Just who holds which card in which slot, without turn or phase. */
	private String handsOnly() {
		StringBuilder sb = new StringBuilder();
		for (PlayerState p : game.players()) {
			p.hand().slots().forEach(s -> sb.append(p.playerId()).append(s.index()).append("=").append(s.card().id()).append(";"));
		}
		return sb.toString();
	}
}
