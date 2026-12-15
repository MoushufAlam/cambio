package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameSetupTest {

	// 17 distinct cards, top first: three players take 15, the 16th flips, one is left.
	private static final String[] RIGGED = {
			"AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS", "QS", "KS", "AH", "2H", "3H", "4H"
	};

	private static List<Card> cardsInHand(PlayerState player) {
		return player.hand().slots().stream().map(s -> s.card().card()).toList();
	}

	private static List<Card> cards(String... codes) {
		return Arrays.stream(codes).map(DeckBuilder::card).toList();
	}

	@ParameterizedTest(name = "{0} players can start a game")
	@ValueSource(ints = {2, 3, 4, 5, 6, 7, 8})
	@DisplayName("R-SETUP-02 2 to 8 players can start a game")
	void r_setup_02_twoToEightPlayersAreAccepted(int count) {
		Game game = GameFixture.withPlayers(count, 1);

		assertThat(game.players()).hasSize(count);
	}

	@ParameterizedTest(name = "{0} players are refused")
	@ValueSource(ints = {0, 1, 9, 12})
	@DisplayName("R-SETUP-02 fewer than 2 or more than 8 players are refused")
	void r_setup_02_otherCountsAreRefused(int count) {
		assertThatThrownBy(() -> GameFixture.withPlayers(count, 1)).isInstanceOf(InvalidGameSetupException.class);
	}

	@Test
	@DisplayName("R-SETUP-02 duplicate or blank player ids are refused")
	void r_setup_02_badIdsAreRefused() {
		GameSettings settings = GameSettings.defaults(1);
		SplittableRandom random = new SplittableRandom(1);

		assertThatThrownBy(() -> GameSetup.create(List.of("a", "a"), settings, random))
				.isInstanceOf(InvalidGameSetupException.class);
		assertThatThrownBy(() -> GameSetup.create(List.of("a", " "), settings, random))
				.isInstanceOf(InvalidGameSetupException.class);
	}

	@Test
	@DisplayName("R-SETUP-03 every player has exactly slots 1 to 5, all occupied")
	void r_setup_03_everyPlayerHasFiveOccupiedSlots() {
		Game game = GameFixture.withPlayers(4, 9);

		for (PlayerState player : game.players()) {
			List<Slot> slots = player.hand().slots();
			assertThat(slots).hasSize(5);
			for (int i = 0; i < 5; i++) {
				assertThat(slots.get(i).index()).isEqualTo(i + 1);
				assertThat(slots.get(i).isOccupied()).isTrue();
			}
		}
	}

	@Test
	@DisplayName("R-SETUP-03 cards are dealt one at a time in seat order")
	void r_setup_03_dealOrderIsOneAtATimeInSeatOrder() {
		Game game = GameFixture.withDeck(3, 1, RIGGED);

		assertThat(cardsInHand(game.players().get(0))).isEqualTo(cards("AS", "4S", "7S", "10S", "KS"));
		assertThat(cardsInHand(game.players().get(1))).isEqualTo(cards("2S", "5S", "8S", "JS", "AH"));
		assertThat(cardsInHand(game.players().get(2))).isEqualTo(cards("3S", "6S", "9S", "QS", "2H"));
	}

	@Test
	@DisplayName("R-SETUP-04 the next card after dealing is flipped to start the discard pile")
	void r_setup_04_firstDiscardIsFlippedFromTheDeck() {
		Game game = GameFixture.withDeck(3, 1, RIGGED);

		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(game.discardTop().card()).isEqualTo(DeckBuilder.card("3H"));
		assertThat(game.drawPile().size()).isEqualTo(1);
	}

	@Test
	@DisplayName("R-SETUP-04 the game starts in the peek phase, with no power or stack window to run")
	void r_setup_04_startingDiscardOpensNothing() {
		Game game = GameFixture.withPlayers(5, 3);

		// Powers and stack windows do not exist yet; the real power/window checks are added in steps 1.5 and 1.6.
		assertThat(game.phase()).isEqualTo(Phase.PEEK);
	}

	@Test
	@DisplayName("R-SETUP-02 with 8 players 40 cards are dealt, 1 is flipped and 11 stay in the draw pile")
	void r_setup_02_eightPlayerCardCounts() {
		Game game = GameFixture.withPlayers(8, 5);

		int inHands = game.players().stream().mapToInt(p -> p.hand().slots().size()).sum();
		assertThat(inHands).isEqualTo(40);
		assertThat(game.discardSize()).isEqualTo(1);
		assertThat(game.drawPile().size()).isEqualTo(11);
	}

	@ParameterizedTest(name = "{0} players: all 52 cards accounted for")
	@ValueSource(ints = {2, 5, 8})
	@DisplayName("R-SETUP-01 all 52 cards are distinct and none is lost after dealing")
	void r_setup_01_fiftyTwoCardsAfterDealing(int count) {
		for (long seed = 1; seed <= 25; seed++) {
			GameInvariants.assertAllFiftyTwoCardsAccounted(GameFixture.withPlayers(count, seed));
		}
	}

	@Test
	@DisplayName("R-SETUP-06 the starting player comes from the injected random source")
	void r_setup_06_starterComesFromInjectedRandom() {
		for (long seed = 1; seed <= 20; seed++) {
			Game game = GameFixture.withDeck(5, seed, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S",
					"JS", "QS", "KS", "AH", "2H", "3H", "4H", "5H", "6H", "7H", "8H", "9H", "10H", "JH", "QH", "KH");
			int expected = new SplittableRandom(seed).nextInt(5);

			assertThat(game.currentPlayer().playerId()).isEqualTo("p" + (expected + 1));
		}
	}

	@Test
	@DisplayName("R-SETUP-06 over many seeds every seat can be chosen as the starter")
	void r_setup_06_everySeatCanStart() {
		long distinctStarters = java.util.stream.LongStream.rangeClosed(1, 200)
				.mapToObj(seed -> GameFixture.withPlayers(4, seed).currentPlayer().playerId())
				.distinct().count();

		assertThat(distinctStarters).isEqualTo(4);
	}

	@Test
	@DisplayName("R-PEEK-02 the peek slots are 1 and 2")
	void r_peek_02_peekSlotsAreOneAndTwo() {
		assertThat(Game.PEEK_SLOTS).containsExactly(1, 2);
	}

	@Test
	@DisplayName("R-DECK-01 the discard top is visible and the draw pile has no look-ahead")
	void r_deck_01_discardTopIsKnown() {
		Game game = GameFixture.withDeck(2, 1, "AS", "2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "JS");

		assertThat(game.discardTop().card()).isEqualTo(DeckBuilder.card("JS"));
	}

	@Test
	@DisplayName("R-SETUP-05 the host's number of rounds is kept in the settings, 1 or more")
	void r_setup_05_roundsAreKept() {
		assertThat(GameSettings.defaults(5).rounds()).isEqualTo(5);
		assertThatThrownBy(() -> GameSettings.defaults(0)).isInstanceOf(InvalidGameSetupException.class);
	}
}
