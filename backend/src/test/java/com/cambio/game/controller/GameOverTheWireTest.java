package com.cambio.game.controller;

import static com.cambio.game.controller.PlayingClient.eventually;
import static com.cambio.game.controller.PlayingClient.payload;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.cambio.game.engine.Card;
import com.cambio.game.engine.DeckBuilder;
import com.cambio.game.engine.DeckFactory;
import com.cambio.game.engine.Game;
import com.cambio.game.engine.GameInvariants;
import com.cambio.game.service.GameService;
import com.cambio.game.service.ManualTimer;
import com.cambio.game.service.RiggedGameFactory;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.service.RoomService;

/** Whole games through real sockets (step 2.3). Timers are fired by hand; the first seat always starts. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(GameOverTheWireTest.Rigged.class)
class GameOverTheWireTest {

	@TestConfiguration
	static class Rigged {
		@Bean
		@Primary
		RiggedGameFactory riggedGameFactory() {
			return new RiggedGameFactory();
		}

		@Bean
		@Primary
		ManualTimer manualTimer() {
			return new ManualTimer();
		}
	}

	private static final Pattern CARD = Pattern.compile("\"rank\":\"([A-Z]+)\",\"suit\":\"([A-Z]+)\"");

	@LocalServerPort
	private int port;
	@Autowired
	private RoomService rooms;
	@Autowired
	private GameService games;
	@Autowired
	private RiggedGameFactory factory;
	@Autowired
	private ManualTimer timer;
	@Autowired
	private SimpMessagingTemplate server;

	private final List<PlayingClient> clients = new ArrayList<>();

	@AfterEach
	void closeSockets() {
		clients.forEach(PlayingClient::close);
	}

	/** Seats the named players and connects them all. */
	private List<PlayingClient> table(String... names) throws Exception {
		RoomAccessResponse host = rooms.createRoom(new CreateRoomRequest(names[0], new SettingsRequest(2, null, null, null, null, null, null, null, null, "JOIN_ORDER")));
		List<PlayingClient> table = new ArrayList<>();
		table.add(new PlayingClient(port, host, server));
		for (int i = 1; i < names.length; i++) {
			table.add(new PlayingClient(port, rooms.joinRoom(host.code(), new JoinRoomRequest(names[i])), server));
		}
		clients.addAll(table);
		return table;
	}

	private long version(PlayingClient c) {
		return rooms.getRoom(c.who.code()).version();
	}

	/** Sends a command and waits until everyone at the table has the picture that followed it. */
	private void play(List<PlayingClient> table, PlayingClient who, String type, Map<String, Object> fields) {
		long before = version(who);
		who.send(type, fields == null ? null : payload(fields));
		eventually(type + " is carried out", () -> version(who) > before);
		allUpToDate(table);
	}

	private void timeUp(List<PlayingClient> table) {
		timer.running().fire();
		allUpToDate(table);
	}

	private void allUpToDate(List<PlayingClient> table) {
		long now = version(table.get(0));
		eventually("everyone has view " + now, () -> table.stream().allMatch(c -> c.viewVersion() >= now));
	}

	private static Set<String> cards(String... codes) {
		return Arrays.stream(codes).map(DeckBuilder::card).map(c -> c.rank() + " " + c.suit()).collect(Collectors.toCollection(TreeSet::new));
	}

	private static Set<String> everyCardEverSent(PlayingClient client) {
		Set<String> found = new TreeSet<>();
		for (String frame : client.frames) {
			Matcher m = CARD.matcher(frame);
			while (m.find()) {
				found.add(m.group(1) + " " + m.group(2));
			}
		}
		return found;
	}

	private static Set<String> plus(Set<String> a, Set<String> b) {
		Set<String> all = new TreeSet<>(a);
		all.addAll(b);
		return all;
	}

	@Test
	@DisplayName("R-SEC-02 a full round over the wire: each player's socket carries exactly the cards that player may see, nothing more")
	void r_sec_02_fullRoundAndWireLeakTest() throws Exception {
		// Asha: 2S 5S 8S 2H 5H | Ravi: 3S 6S 9S 3H 6H | Meena: 4S 7S 10S 4H 7H | flipped 8H | then 9D QS JS 10D
		factory.useDeck("2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "2H", "3H", "4H", "5H", "6H", "7H", "8H",
				"9D", "QS", "JS", "10D", "KD", "9C", "10C", "3D", "2D", "4D");
		List<PlayingClient> table = table("Asha", "Ravi", "Meena");
		PlayingClient asha = table.get(0);
		PlayingClient ravi = table.get(1);
		PlayingClient meena = table.get(2);

		play(table, asha, "START_GAME", null);
		timeUp(table);
		play(table, asha, "DRAW_DECK", null);
		assertThat((String) asha.view("$.view.heldCard.card.rank")).isEqualTo("NINE");
		assertThat((Object) ravi.view("$.view.heldCard")).isNull();
		play(table, asha, "SWAP", Map.of("slot", 3));

		// Ravi stacks a 3 on the 8: wrong, everyone sees it, his penalty card (the Queen) stays hidden even from him.
		int window = asha.view("$.view.stackWindow.id");
		play(table, ravi, "STACK", Map.of("slot", 1, "windowId", window));
		assertThat((int) meena.view("$.view.seats[1].slots.length()")).isEqualTo(6);
		timeUp(table);

		// Ravi throws the Jack and looks at Meena's slot 3: only he learns it is the 10 of spades.
		play(table, ravi, "DRAW_DECK", null);
		play(table, ravi, "DISCARD", null);
		timeUp(table);   // R-STACK-08: the stack time comes first, then the power unlocks
		play(table, ravi, "USE_POWER", Map.of("targetPlayerId", meena.who.playerId(), "targetSlot", 3));
		Set<String> everyone = cards("8H", "8S", "3S", "JS");
		assertThat(everyCardEverSent(asha)).isEqualTo(plus(everyone, cards("2S", "5S", "9D")));
		assertThat(everyCardEverSent(ravi)).isEqualTo(plus(everyone, cards("6S", "10S")));
		assertThat(everyCardEverSent(meena)).isEqualTo(plus(everyone, cards("4S", "7S")));
		timeUp(table);

		// Meena throws a 10 and stacks her own 10.
		play(table, meena, "DRAW_DECK", null);
		play(table, meena, "DISCARD", null);
		play(table, meena, "STACK", Map.of("slot", 3, "windowId", meena.view("$.view.stackWindow.id")));
		timeUp(table);
		everyone = cards("8H", "8S", "3S", "JS", "10D", "10S");
		assertThat(everyCardEverSent(asha)).isEqualTo(plus(everyone, cards("2S", "5S", "9D")));
		assertThat(everyCardEverSent(ravi)).isEqualTo(plus(everyone, cards("6S")));
		assertThat(everyCardEverSent(meena)).isEqualTo(plus(everyone, cards("4S", "7S")));

		play(table, asha, "CALL_CAMBIO", null);

		// Asha 2+5+9+2+5 = 23, Ravi 3+6+9+3+6+Q = 37, Meena 4+7+4+7 = 22: Asha is wrong, +20.
		for (PlayingClient client : table) {
			assertThat((List<?>) client.view("$.view.lastRound.players[*].roundScore")).isEqualTo(List.of(43, 37, 22));
			assertThat(everyCardEverSent(client)).as("the draw pile is never shown").doesNotContainAnyElementsOf(cards("KD", "9C", "10C", "3D", "2D", "4D"));
			assertThat(String.join("", client.frames)).doesNotContain(asha.who.token()).doesNotContain(ravi.who.token()).doesNotContain(meena.who.token());
			assertThat(client.errors).isEmpty();
		}
	}

	@Test
	@DisplayName("R-SEC-03 a refusal reaches only its sender, and broken messages are answered without breaking the socket")
	void r_sec_03_refusalsArePrivate() throws Exception {
		factory.useDeck("2S", "3S", "5S", "6S", "8S", "9S", "2H", "3H", "5H", "6H", "8H", "9D", "10D");
		List<PlayingClient> table = table("Asha", "Ravi");
		PlayingClient asha = table.get(0);
		PlayingClient ravi = table.get(1);
		play(table, asha, "START_GAME", null);
		timeUp(table);

		ravi.send("DRAW_DECK", null);
		assertThat(ravi.nextErrorCode()).isEqualTo("NOT_YOUR_TURN");
		ravi.sendRaw("{not json");
		assertThat(ravi.nextErrorCode()).isEqualTo("BAD_REQUEST");
		ravi.sendRaw("{\"commandId\":\"x\",\"type\":\"GIVE_ME_ALL_CARDS\"}");
		assertThat(ravi.nextErrorCode()).isEqualTo("BAD_REQUEST");
		ravi.sendRaw("{\"commandId\":\"\",\"type\":\"DRAW_DECK\"}");
		assertThat(ravi.nextErrorCode()).isEqualTo("VALIDATION_FAILED");
		// Claiming to be someone else in the message changes nothing.
		ravi.sendRaw("{\"commandId\":\"y\",\"type\":\"DRAW_DECK\",\"playerId\":\"" + asha.who.playerId() + "\"}");
		assertThat(ravi.nextErrorCode()).isIn("NOT_YOUR_TURN", "BAD_REQUEST");

		assertThat(asha.errors).isEmpty();
		play(table, asha, "DRAW_DECK", null);
	}

	@Test
	@DisplayName("R-ROOM-04 a player who reconnects gets their current picture at once, and only theirs")
	void r_room_04_reconnectGetsTheView() throws Exception {
		factory.useDeck("2S", "3S", "5S", "6S", "8S", "9S", "2H", "3H", "5H", "6H", "8H", "9D", "10D");
		List<PlayingClient> table = table("Asha", "Ravi");
		play(table, table.get(0), "START_GAME", null);
		table.get(1).close();

		PlayingClient back = new PlayingClient(port, table.get(1).who, server);
		clients.add(back);
		back.subscribe("/app/room/" + back.who.code() + "/view");

		eventually("view arrives", () -> back.viewVersion() > 0);
		assertThat(everyCardEverSent(back)).isEqualTo(cards("8H", "3S", "6S"));
	}

	@Test
	@DisplayName("R-ROOM-04 over real sockets: when a player's tab closes the others see a countdown for them, and coming back removes it")
	void r_room_04_dropAndReturnOverTheWire() throws Exception {
		factory.useDeck("2S", "3S", "5S", "6S", "8S", "9S", "2H", "3H", "5H", "6H", "8H", "9D", "10D");
		List<PlayingClient> table = table("Asha", "Ravi");
		PlayingClient asha = table.get(0);
		PlayingClient ravi = table.get(1);
		play(table, asha, "START_GAME", null);
		long beforeDrop = version(asha);

		ravi.close();

		eventually("Asha sees Ravi's countdown", () -> !asha.<java.util.Map<String, Object>>view("$.absentUntilEpochMs").isEmpty());
		java.util.Map<String, Object> absent = asha.view("$.absentUntilEpochMs");
		assertThat(absent).containsOnlyKeys(ravi.who.playerId());
		assertThat(((Number) absent.get(ravi.who.playerId())).longValue())
				.isBetween(System.currentTimeMillis() + 50_000, System.currentTimeMillis() + 61_000);
		assertThat(version(asha)).isGreaterThan(beforeDrop);

		PlayingClient back = new PlayingClient(port, ravi.who, server);
		clients.add(back);

		eventually("the countdown is gone", () -> asha.<java.util.Map<String, Object>>view("$.absentUntilEpochMs").isEmpty());
	}

	@Test
	@DisplayName("R-STACK-09 stack race: 4 players stack at the same moment, 100 times; exactly the matching cards leave and no card is lost")
	void r_stack_09_stackRace() throws Exception {
		List<String> deck = new ArrayList<>(List.of("2S", "4H", "4D", "4C", "3S", "5S", "6S", "7S", "2H", "3H", "5H", "6H", "2D", "3D", "5D", "6D",
				"2C", "3C", "5C", "6C", "9H", "4S"));
		Set<Card> used = deck.stream().map(DeckBuilder::card).collect(Collectors.toSet());
		Map<Card, String> codeOf = new HashMap<>();
		for (String r : List.of("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")) {
			for (String s : List.of("S", "H", "D", "C")) {
				codeOf.put(DeckBuilder.card(r + s), r + s);
			}
		}
		DeckFactory.standard().stream().filter(c -> !used.contains(c)).map(codeOf::get).forEach(deck::add);
		factory.useDeck(deck.toArray(new String[0]));

		for (int round = 0; round < 100; round++) {
			List<PlayingClient> table = table("P1", "P2", "P3", "P4");
			PlayingClient thrower = table.get(0);
			String code = thrower.who.code();
			play(table, thrower, "START_GAME", null);
			// B-0010: this test keeps 100 rooms open, so say which timer: the 8 second peek, not another room's countdown.
			timer.running(java.time.Duration.ofSeconds(8)).fire();
			allUpToDate(table);
			play(table, thrower, "DRAW_DECK", null);
			play(table, thrower, "DISCARD", null);   // the 4 of spades; P2, P3 and P4 each hold a 4 in slot 1
			int window = thrower.view("$.view.stackWindow.id");

			CountDownLatch go = new CountDownLatch(1);
			List<Thread> threads = new ArrayList<>();
			for (PlayingClient client : table) {
				threads.add(Thread.startVirtualThread(() -> {
					try {
						go.await();
					} catch (InterruptedException e) {
						throw new IllegalStateException(e);
					}
					for (int slot : new int[] {1, 2, 1}) {   // slot 1 twice: one of the two tries must fail cleanly
						client.send("STACK", payload(Map.of("slot", slot, "windowId", window)));
					}
				}));
			}
			go.countDown();
			for (Thread t : threads) {
				t.join();
			}
			eventually("all 12 stacks handled", () -> games.actionLog(code).stream().filter(e -> e.action().equals("STACK")).count() == 12);
			allUpToDate(table);

			Game game = rooms.withRoom(code, room -> room.game().game());
			GameInvariants.assertAllFiftyTwoCardsAccounted(game);
			for (int p = 1; p <= 3; p++) {
				assertThat(game.players().get(p).hand().slot(1).isOccupied()).as("P%d's 4 left", p + 1).isFalse();
				assertThat(game.players().get(p).hand().slots()).as("one wrong stack, one penalty").hasSize(6);
				assertThat(table.get(p).nextErrorCode()).isEqualTo("SLOT_EMPTY");
			}
			assertThat(game.players().get(0).hand().slots()).as("three wrong stacks").hasSize(8);
			assertThat(game.discardSize()).isEqualTo(5);
			assertThat(thrower.errors).isEmpty();
			table.forEach(PlayingClient::close);
		}
	}
}
