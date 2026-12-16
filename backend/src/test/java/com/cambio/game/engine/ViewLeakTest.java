package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.dto.CardView;
import com.cambio.game.dto.SlotState;
import com.cambio.game.dto.SlotView;
import com.cambio.game.engine.Command.AceSwap;
import com.cambio.game.engine.Command.CallCambio;
import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SkipPower;
import com.cambio.game.engine.Command.Stack;
import com.cambio.game.engine.Command.UseAce;
import com.cambio.game.engine.Command.UseQueen;

import tools.jackson.databind.json.JsonMapper;

/**
 * The leak test (step 1.8). A scripted 3-player game with a known deck is played step by step. At every
 * step, every player's view and the events they would receive are turned into JSON, and no card the
 * player is not entitled to may appear in it. The same checks also insist that the cards they ARE
 * entitled to do appear, so the detector cannot silently find nothing.
 */
class ViewLeakTest {

	// p1: 2S 5S 8S 2H 5H | p2: 3S 6S 9S 3H 6H | p3: 4S 7S 10S 4H 7H | flipped 8H | draw pile: QS JS AS KS 9D 10D 3D 2D
	private static final String[] DECK = {
			"2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "2H", "3H", "4H", "5H", "6H", "7H", "8H",
			"QS", "JS", "AS", "KS", "9D", "10D", "3D", "2D"
	};
	private static final List<String> VIEWERS = List.of("p1", "p2", "p3");

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
	private final ViewProjector views = new ViewProjector(clock);
	private final EventProjector eventViews = new EventProjector();
	private final RevealFactory revealFactory = new RevealFactory();
	private final JsonMapper json = JsonMapper.builder().build();
	private final GameEngine engine = GameFixture.engine(5);

	private Game game;
	private List<Reveal> active = new ArrayList<>();
	private List<GameEvent> lastEvents = List.of();
	private long version;

	private static Set<Card> cards(String... codes) {
		Set<Card> set = new HashSet<>();
		for (String code : codes) {
			set.add(DeckBuilder.card(code));
		}
		return set;
	}

	private static String detector(Card card) {
		return "\"rank\":\"" + card.rank().name() + "\",\"suit\":\"" + card.suit().name() + "\"";
	}

	private Set<Card> everyCardInTheGame() {
		Set<Card> all = new HashSet<>();
		game.players().forEach(p -> p.hand().slots().stream().filter(Slot::isOccupied).forEach(s -> all.add(s.card().card())));
		game.drawPile().cardsTopFirst().forEach(c -> all.add(c.card()));
		game.discardCardsBottomFirst().forEach(c -> all.add(c.card()));
		if (game.heldCard() != null) {
			all.add(game.heldCard().card());
		}
		return all;
	}

	private String payload(String viewer) throws Exception {
		return json.writeValueAsString(views.viewFor(game, viewer, version, active)) + "\n"
				+ json.writeValueAsString(eventViews.project(lastEvents, viewer));
	}

	/** Checks every viewer's payload at this step against what that viewer may know. The discard top is public (R-DECK-01). */
	private void check(String step, Set<Card> forP1, Set<Card> forP2, Set<Card> forP3) throws Exception {
		List<Set<Card>> allowedPerViewer = List.of(forP1, forP2, forP3);
		for (int i = 0; i < VIEWERS.size(); i++) {
			String viewer = VIEWERS.get(i);
			Set<Card> allowed = new HashSet<>(allowedPerViewer.get(i));
			allowed.add(game.discardTop().card());
			String text = payload(viewer);
			for (Card card : everyCardInTheGame()) {
				if (allowed.contains(card)) {
					assertThat(text).as("%s: %s should see %s", step, viewer, card).contains(detector(card));
				} else {
					assertThat(text).as("%s: %s must NOT see %s", step, viewer, card).doesNotContain(detector(card));
				}
			}
		}
	}

	/** The same check with the events left out, so a card that an event also carries must be in the view itself. */
	private void checkViewOnly(String step, Set<Card> forP1, Set<Card> forP2, Set<Card> forP3) throws Exception {
		List<GameEvent> saved = lastEvents;
		lastEvents = List.of();
		check(step, forP1, forP2, forP3);
		lastEvents = saved;
	}

	private void check(String step, Set<Card> same) throws Exception {
		check(step, same, same, same);
	}

	private void act(Command command) {
		lastEvents = engine.apply(game, command);
		afterEvents();
	}

	private void afterEvents() {
		active = revealFactory.update(game, active, lastEvents, clock.instant());
		version++;
	}

	@Test
	@DisplayName("R-SEC-02 leak test: at every step of a scripted game no player's payload holds a card they may not see")
	void r_sec_02_noPayloadHoldsAForbiddenCard() throws Exception {
		game = GameSetup.create(GameFixture.ids(3), GameSettings.defaults(3), DeckBuilder.of(DECK), forcedStarter());

		// Peek (R-PEEK-01, R-PEEK-03): each player sees only their own slots 1 and 2.
		for (String viewer : VIEWERS) {
			active.addAll(revealFactory.forPeek(game, viewer, clock.instant()));
		}
		check("peek", cards("2S", "5S"), cards("3S", "6S"), cards("4S", "7S"));
		clock.advance(Duration.ofSeconds(9));
		check("peek over: own face-down cards carry no value after the reveal expired", Set.of());
		lastEvents = engine.endPeek(game);
		afterEvents();

		// A draw: only the drawer sees the card (R-TURN-02).
		act(new DrawFromDeck("p1"));
		check("p1 draws", cards("QS"), Set.of(), Set.of());

		// The Queen is thrown, so it is public, and the old discard top is not shown any more.
		act(new DiscardDrawn("p1"));
		check("p1 throws the Queen", Set.of());

		// Queen power: only p1 sees their own slot 3 (R-POWER-03).
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: stack time first
		afterEvents();
		act(new UseQueen("p1", 3));
		check("p1 views own slot 3", cards("8S"), Set.of(), Set.of());
		checkViewOnly("p1 views own slot 3 (view without events)", cards("8S"), Set.of(), Set.of());
		clock.advance(Duration.ofSeconds(9));
		lastEvents = List.of();
		afterEvents();
		check("9 s after the Queen view: p1 still sees it (limit is 10 s)", cards("8S"), Set.of(), Set.of());
		clock.advance(Duration.ofSeconds(2));
		afterEvents();
		check("p1's view has expired", Set.of());

		// Wrong stack: everyone sees the card for 3 seconds (R-PEN-03), the penalty card stays hidden even from its owner (R-PEN-01).
		act(new Stack("p2", 1, game.stackWindow().id()));
		check("p2 stacks wrongly", cards("3S"));
		checkViewOnly("p2 stacks wrongly (view without events)", cards("3S"), cards("3S"), cards("3S"));
		clock.advance(Duration.ofSeconds(4));
		lastEvents = List.of();
		afterEvents();
		check("wrong-stack flash is over", Set.of());
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());
		afterEvents();

		// Ace power: p2 views p3's slot 2, then swaps it with own slot 4 (R-POWER-01).
		act(new DrawFromDeck("p2"));
		check("p2 draws the Ace", Set.of(), cards("AS"), Set.of());
		act(new DiscardDrawn("p2"));
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: stack time first
		afterEvents();
		act(new UseAce("p2", "p3", 2));
		check("p2 views p3's slot 2", Set.of(), cards("7S"), Set.of());
		act(new AceSwap("p2", 4));
		check("Ace swap: both cards stay face down, and the old reveal is gone", Set.of());
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());
		afterEvents();

		// King thrown and skipped; then p1 calls Cambio and every hand is shown (R-CAMBIO-04).
		act(new DrawFromDeck("p3"));
		check("p3 draws the King", Set.of(), Set.of(), cards("KS"));
		act(new DiscardDrawn("p3"));
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: stack time first
		afterEvents();
		act(new SkipPower("p3"));
		check("King skipped", Set.of());
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());
		afterEvents();
		act(new CallCambio("p1"));
		assertThat(game.phase()).isEqualTo(Phase.ROUND_OVER);
		Set<Card> everyHand = new HashSet<>();
		game.players().forEach(p -> p.hand().slots().stream().filter(Slot::isOccupied).forEach(s -> everyHand.add(s.card().card())));
		check("round over: every hand is shown, the draw pile and old discards are not", everyHand);
	}

	@Test
	@DisplayName("R-POWER-10 a power view is hidden when the turn is over, even with time left; during the stack window it is still visible")
	void r_power_10_viewIsHiddenWhenTheTurnIsOver() throws Exception {
		game = GameSetup.create(GameFixture.ids(3), GameSettings.defaults(3), DeckBuilder.of(DECK), forcedStarter());
		lastEvents = engine.endPeek(game);
		afterEvents();
		act(new DrawFromDeck("p1"));
		act(new DiscardDrawn("p1"));
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: stack time first
		afterEvents();
		act(new UseQueen("p1", 3));
		checkViewOnly("window open, 0 s used: p1 still sees the card (R-POWER-09 lets them stack it)", cards("8S"), Set.of(), Set.of());
		clock.advance(Duration.ofSeconds(2));

		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());
		afterEvents();

		check("turn over after 2 s of 8: hidden", Set.of());
	}

	@Test
	@DisplayName("R-PEEK-01 when the peek ends the start cards are hidden, even with time left")
	void r_peek_01_peekEndsEarly() throws Exception {
		game = GameSetup.create(GameFixture.ids(3), GameSettings.defaults(3), DeckBuilder.of(DECK), forcedStarter());
		for (String viewer : VIEWERS) {
			active.addAll(revealFactory.forPeek(game, viewer, clock.instant()));
		}
		clock.advance(Duration.ofSeconds(1));

		lastEvents = engine.endPeek(game);
		afterEvents();

		check("peek ended after 1 s of 8", Set.of());
	}

	@Test
	@DisplayName("R-SEC-02 the view's slot type cannot hold a card: a slot is only a number and FACE_DOWN or EMPTY")
	void r_sec_02_slotViewCannotHoldACard() {
		assertThat(SlotView.class.getRecordComponents()).extracting(RecordComponent::getName, c -> c.getType())
				.containsExactly(org.assertj.core.groups.Tuple.tuple("slot", int.class), org.assertj.core.groups.Tuple.tuple("state", SlotState.class));
		assertThat(SlotState.values()).extracting(Enum::name).containsExactly("FACE_DOWN", "EMPTY");
	}

	@Test
	@DisplayName("R-SEC-02 the detector itself works: a CardView is written as the pattern the leak test searches for")
	void r_sec_02_detectorMatchesTheWireFormat() throws Exception {
		String text = json.writeValueAsString(new CardView("QUEEN", "SPADES"));

		assertThat(text).contains(detector(DeckBuilder.card("QS")));
	}

	@Test
	@DisplayName("R-SEC-04 a view carries no card instance ids")
	void r_sec_04_viewsCarryNoCardIds() throws Exception {
		game = GameSetup.create(GameFixture.ids(3), GameSettings.defaults(3), DeckBuilder.of(DECK), forcedStarter());
		for (String viewer : VIEWERS) {
			String text = payload(viewer);
			for (PlayerState p : game.players()) {
				for (Slot s : p.hand().slots()) {
					assertThat(text).doesNotContain(s.card().id());
				}
			}
		}
	}

	@Test
	@DisplayName("R-PEEK-03 sample payloads of p1 and p2 at the same moment: p1 just viewed own slot 3 with a Queen (printed for the owner)")
	void r_peek_03_samplePayloadsForTheOwner() throws Exception {
		game = GameSetup.create(GameFixture.ids(3), GameSettings.defaults(3), DeckBuilder.of(DECK), forcedStarter());
		lastEvents = engine.endPeek(game);
		afterEvents();
		act(new DrawFromDeck("p1"));
		act(new DiscardDrawn("p1"));
		lastEvents = engine.closeStackWindow(game, game.stackWindow().id());   // R-STACK-08: stack time first
		afterEvents();
		act(new UseQueen("p1", 3));
		String p1 = payload("p1");
		String p2 = payload("p2");

		System.out.println("SAMPLE p1: " + p1);
		System.out.println("SAMPLE p2: " + p2);
		assertThat(p1).contains(detector(DeckBuilder.card("8S")));
		assertThat(p2).doesNotContain(detector(DeckBuilder.card("8S")));
	}

	/** A random source that makes seat 0 (p1) the starter. */
	private static SplittableRandom forcedStarter() {
		for (long seed = 1; seed < 1000; seed++) {
			if (new SplittableRandom(seed).nextInt(3) == 0) {
				return new SplittableRandom(seed);
			}
		}
		throw new IllegalStateException("no seed");
	}
}
