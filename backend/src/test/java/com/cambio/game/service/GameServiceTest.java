package com.cambio.game.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.dto.CommandRequest;
import com.cambio.game.dto.CommandRequest.Payload;
import com.cambio.game.dto.CommandRequest.Type;
import com.cambio.game.dto.EventView;
import com.cambio.game.dto.GameViewMessage;
import com.cambio.game.engine.Game;
import com.cambio.game.engine.GameInvariants;
import com.cambio.game.engine.MutableClock;
import com.cambio.game.engine.Phase;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.model.RoomState;
import com.cambio.room.repository.InMemoryRoomRepository;
import com.cambio.room.service.PlayerTokenService;
import com.cambio.room.service.RoomChanged;
import com.cambio.room.service.RoomCodeGenerator;
import com.cambio.room.service.RoomService;

import tools.jackson.databind.json.JsonMapper;

/** The game service with a fake clock and timers fired by hand. Asha (first seat) always starts. */
class GameServiceTest {

	// Asha: 2S 5S 8S 2H 5H | Ravi: 3S 6S 9S 3H 6H | Meena: 4S 7S 10S 4H 7H | flipped 8H | draw pile: 9D QS JS 10D KD 9C 10C 3D 2D 4D
	private static final String[] DECK = {"2S", "3S", "4S", "5S", "6S", "7S", "8S", "9S", "10S", "2H", "3H", "4H", "5H", "6H", "7H", "8H",
			"9D", "QS", "JS", "10D", "KD", "9C", "10C", "3D", "2D", "4D"};

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
	private final ManualTimer timer = new ManualTimer();
	private final RiggedGameFactory factory = new RiggedGameFactory();
	private final List<GameChanged> sent = new ArrayList<>();
	private final List<RoomChanged> roomEvents = new ArrayList<>();
	private RoomService rooms;
	private GameService games;
	private RoomAccessResponse asha;
	private RoomAccessResponse ravi;
	private RoomAccessResponse meena;
	private int commandCount;

	@BeforeEach
	void threePlayersInARoom() {
		SecureRandom random = new SecureRandom();
		rooms = new RoomService(new InMemoryRoomRepository(), new RoomCodeGenerator(random), new PlayerTokenService(random), clock, random,
				event -> {
					roomEvents.add((RoomChanged) event);
					games.onRoomChanged((RoomChanged) event);
				});
		games = new GameService(rooms, factory, timer, new ActionLog(clock, JsonMapper.builder().build()), event -> sent.add((GameChanged) event),
				clock, 1000);
		factory.useDeck(DECK);
		asha = rooms.createRoom(new CreateRoomRequest("Asha", new SettingsRequest(2, null, null, null, null, null, null, null, null, "JOIN_ORDER")));
		ravi = rooms.joinRoom(asha.code(), new JoinRoomRequest("Ravi"));
		meena = rooms.joinRoom(asha.code(), new JoinRoomRequest("Meena"));
		// Real players have a connection open; a player without one gets the reconnect countdown.
		rooms.connect(asha.code(), asha.token(), "s-asha");
		rooms.connect(asha.code(), ravi.token(), "s-ravi");
		rooms.connect(asha.code(), meena.token(), "s-meena");
	}

	private void send(RoomAccessResponse who, Type type, Payload payload) {
		games.handle(who.code(), who.playerId(), new CommandRequest("c" + (++commandCount), type, payload));
	}

	private void send(RoomAccessResponse who, Type type) {
		send(who, type, null);
	}

	private void assertRefused(String code, RoomAccessResponse who, Type type, Payload payload) {
		String before = snapshot();
		int messages = sent.size();
		assertThatThrownBy(() -> send(who, type, payload)).isInstanceOfSatisfying(CommandRejectedException.class,
				e -> assertThat(e.code()).isEqualTo(code));
		assertThat(snapshot()).as("state after a refused command").isEqualTo(before);
		assertThat(sent).as("nobody else hears about it").hasSize(messages);
	}

	private Game game() {
		return rooms.withRoom(asha.code(), room -> room.game() == null ? null : room.game().game());
	}

	private String snapshot() {
		return game() == null ? "no game" : GameInvariants.snapshot(game());
	}

	private RoomState roomState() {
		return RoomState.valueOf(rooms.getRoom(asha.code()).state());
	}

	private GameViewMessage view(RoomAccessResponse who) {
		return games.currentView(who.code(), who.playerId()).orElseThrow();
	}

	private List<String> lastEvents() {
		return sent.get(sent.size() - 1).events().events().stream().map(EventView::type).toList();
	}

	private void startAndEndPeek() {
		send(asha, Type.START_GAME);
		timer.running().fire();
	}

	private void drawAndDiscard(RoomAccessResponse who) {
		send(who, Type.DRAW_DECK);
		send(who, Type.DISCARD);
	}

	// ---------- starting ----------

	@Test
	@DisplayName("R-PEEK-02 the host starts the game: everyone gets their own 2-card peek and the room is locked")
	void r_peek_02_startGivesEveryoneTheirPeek() {
		send(asha, Type.START_GAME);

		assertThat(roomState()).isEqualTo(RoomState.PLAYING);
		for (RoomAccessResponse who : List.of(asha, ravi, meena)) {
			assertThat(view(who).view().reveals()).hasSize(2).allMatch(r -> r.ownerId().equals(who.playerId()) && r.slot() <= 2);
		}
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(8));
		assertThat(view(asha).waitEndsAtEpochMs()).isEqualTo(clock.instant().plusSeconds(8).toEpochMilli());
		assertThat(view(asha).names()).containsEntry(ravi.playerId(), "Ravi");
	}

	@Test
	@DisplayName("R-ROOM-09 only the host can start, only with 2 players, and only once")
	void r_room_09_whoCanStart() {
		assertRefused("NO_GAME", ravi, Type.DRAW_DECK, null);
		assertRefused("NOT_HOST", ravi, Type.START_GAME, null);
		send(asha, Type.START_GAME);
		assertRefused("GAME_ALREADY_STARTED", asha, Type.START_GAME, null);

		RoomAccessResponse alone = rooms.createRoom(new CreateRoomRequest("Solo", new SettingsRequest(1, null, null, null, null, null, null, null, null)));
		assertThatThrownBy(() -> send(alone, Type.START_GAME)).hasMessage("NOT_ENOUGH_PLAYERS");
	}

	// ---------- timers ----------

	@Test
	@DisplayName("R-TURN-09 R-STACK-07 each wait gets its own timer: peek, turn, stack window, next turn")
	void r_turn_09_everyWaitHasItsTimer() {
		send(asha, Type.START_GAME);
		timer.running().fire();
		assertThat(game().phase()).isEqualTo(Phase.TURN_START);
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(60));
		ManualTimer.Entry turn = timer.running();

		send(asha, Type.DRAW_DECK);
		assertThat(timer.running()).as("drawing does not restart the turn timer").isSameAs(turn);
		send(asha, Type.DISCARD);
		assertThat(game().phase()).isEqualTo(Phase.STACK_WINDOW);
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(5));

		timer.running().fire();
		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());
		assertThat(timer.liveCount()).as("only one timer at a time").isEqualTo(1);
	}

	@Test
	@DisplayName("R-TURN-09 a turn that times out is skipped, costs a penalty card, and the next player is up")
	void r_turn_09_turnTimeout() {
		startAndEndPeek();

		timer.running().fire();

		assertThat(lastEvents()).containsExactly("TURN_SKIPPED", "PENALTY_CARD_DEALT", "TURN_STARTED");
		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());
	}

	@Test
	@DisplayName("R-TURN-09 turn timer 0 means no timer at all")
	void r_turn_09_timerOff() {
		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(null, null, null, null, null, 0, null, null, null));
		startAndEndPeek();

		assertThat(timer.liveCount()).isZero();
		assertThat(view(asha).waitEndsAtEpochMs()).isNull();
	}

	@Test
	@DisplayName("R-POWER-05 an unused power runs out after its time and the next turn starts")
	void r_power_05_powerTimeout() {
		startAndEndPeek();
		drawAndDiscard(asha);
		timer.running().fire();
		drawAndDiscard(ravi);   // the QS
		timer.running().fire();   // R-STACK-08: the stack time comes first
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(12));

		timer.running().fire();

		assertThat(lastEvents()).containsExactly("POWER_SKIPPED", "TURN_STARTED");
	}

	@Test
	@DisplayName("R-POWER-10, R-STACK-08, R-PEN-04 the host chooses how long cards are seen")
	void r_power_10_hostChoosesViewingTimes() {
		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(null, null, null, null, null, null, null, null, null, null, null, 15, 7, 6));
		String[] jackFirst = DECK.clone();
		jackFirst[16] = "JS";
		jackFirst[18] = "9D";
		factory.useDeck(jackFirst);
		startAndEndPeek();
		drawAndDiscard(asha);
		timer.running().fire();   // R-STACK-08: the stack time comes first

		send(asha, Type.USE_POWER, new Payload(null, ravi.playerId(), 1, null));

		assertThat(timer.running().delay).as("the look after a Jack").isEqualTo(Duration.ofSeconds(7));
		assertThat(view(asha).view().reveals()).singleElement()
				.satisfies(r -> assertThat(r.expiresAtEpochMs()).isEqualTo(clock.instant().plusSeconds(15).toEpochMilli()));
	}

	@Test
	@DisplayName("R-STACK-07 a late timer from an earlier wait changes nothing")
	void r_stack_07_staleTimersDoNothing() {
		send(asha, Type.START_GAME);
		ManualTimer.Entry peek = timer.running();
		peek.fire();
		ManualTimer.Entry turn = timer.running();
		drawAndDiscard(asha);
		ManualTimer.Entry window = timer.running();
		window.fire();
		String before = snapshot();
		int messages = sent.size();

		peek.fire();
		turn.fire();
		window.fire();

		assertThat(snapshot()).isEqualTo(before);
		assertThat(sent).hasSize(messages);
	}

	// ---------- commands ----------

	@Test
	@DisplayName("R-SEC-07 the same commandId sent twice is carried out once")
	void r_sec_07_duplicateCommandIsIgnored() {
		startAndEndPeek();
		CommandRequest draw = new CommandRequest("same", Type.DRAW_DECK, null);
		games.handle(asha.code(), asha.playerId(), draw);
		String before = snapshot();

		games.handle(asha.code(), asha.playerId(), draw);

		assertThat(snapshot()).isEqualTo(before);
	}

	@Test
	@DisplayName("R-SEC-03 out of turn, wrong phase, missing fields and strangers are refused without any change")
	void r_sec_03_illegalCommandsChangeNothing() {
		startAndEndPeek();

		assertRefused("NOT_YOUR_TURN", ravi, Type.DRAW_DECK, null);
		assertRefused("WRONG_PHASE", asha, Type.SWAP, new Payload(1, null, null, null));
		assertRefused("WRONG_PHASE", asha, Type.USE_POWER, new Payload(1, null, null, null));
		assertRefused("VALIDATION_FAILED", asha, Type.SWAP, null);
		assertRefused("STALE_WINDOW", ravi, Type.STACK, new Payload(1, null, null, 77L));
		assertRefused("CAMBIO_TOO_EARLY", asha, Type.CALL_CAMBIO, null);
		assertRefused("INVALID_TOKEN", new RoomAccessResponse(asha.code(), "p_stranger", ""), Type.DRAW_DECK, null);
	}

	@Test
	@DisplayName("R-SEC-07 a player who floods commands is refused; the others are not affected")
	void r_sec_07_commandFlood() {
		GameService strict = new GameService(rooms, factory, timer, new ActionLog(clock, JsonMapper.builder().build()), e -> { }, clock, 3);
		for (int i = 0; i < 3; i++) {
			CommandRequest c = new CommandRequest("f" + i, Type.I_AM_BACK, null);
			assertThatThrownBy(() -> strict.handle(asha.code(), asha.playerId(), c)).hasMessage("NO_GAME");
		}

		assertThatThrownBy(() -> strict.handle(asha.code(), asha.playerId(), new CommandRequest("f9", Type.I_AM_BACK, null))).hasMessage("RATE_LIMITED");
		assertThatThrownBy(() -> strict.handle(asha.code(), ravi.playerId(), new CommandRequest("g1", Type.I_AM_BACK, null))).hasMessage("NO_GAME");
	}

	@Test
	@DisplayName("R-PEEK-04 leaving the screen during a reveal hides it at once and tells the table; without a reveal nothing happens")
	void r_peek_04_screenLeft() {
		send(asha, Type.START_GAME);

		send(ravi, Type.SCREEN_LEFT);

		assertThat(view(ravi).view().reveals()).isEmpty();
		assertThat(view(asha).view().reveals()).hasSize(2);
		assertThat(lastEvents()).containsExactly("SCREEN_LEFT");
		int messages = sent.size();
		send(ravi, Type.SCREEN_LEFT);
		assertThat(sent).hasSize(messages);
	}

	// ---------- host powers, leaving ----------

	@Test
	@DisplayName("R-ROOM-09 the host times out an absent player: no penalty, skipped until they are back; only the host can")
	void r_room_09_hostTimeout() {
		startAndEndPeek();
		assertRefused("NOT_HOST", ravi, Type.HOST_TIMEOUT, new Payload(null, meena.playerId(), null, null));
		assertRefused("VALIDATION_FAILED", asha, Type.HOST_TIMEOUT, new Payload(null, asha.playerId(), null, null));

		send(asha, Type.HOST_TIMEOUT, new Payload(null, ravi.playerId(), null, null));
		drawAndDiscard(asha);
		timer.running().fire();

		assertThat(game().currentPlayer().playerId()).as("Ravi is skipped").isEqualTo(meena.playerId());
		send(ravi, Type.I_AM_BACK);
		assertThat(view(asha).view().seats().get(1).away()).isFalse();
		assertThat(view(asha).view().seats().get(1).slots()).hasSize(5);
	}

	@Test
	@DisplayName("R-ROOM-08 a removed or leaving player is out of the game, and the game ends when one is left")
	void r_room_08_removeAndLeave() {
		startAndEndPeek();

		send(asha, Type.HOST_REMOVE, new Payload(null, meena.playerId(), null, null));

		assertThat(lastEvents()).containsExactly("PLAYER_LEFT");
		assertThat(view(asha).view().seats().get(2).left()).isTrue();
		assertThat(view(asha).names()).containsEntry(meena.playerId(), "Meena");
		assertThat(sent.get(sent.size() - 1).views()).doesNotContainKey(meena.playerId());

		rooms.leaveRoom(asha.code(), asha.token());

		assertThat(game().phase()).isEqualTo(Phase.GAME_OVER);
		assertThat(roomState()).isEqualTo(RoomState.LOBBY);
		assertThat(view(ravi).view().standings().get(0).winner()).isTrue();
		assertThat(timer.liveCount()).isZero();
	}

	// ---------- rounds ----------

	private void playToCambio() {
		for (RoomAccessResponse who : List.of(asha, ravi, meena)) {
			drawAndDiscard(who);
			timer.running().fire();
			if (game().phase() == Phase.AWAITING_POWER) {
				send(who, Type.SKIP_POWER);
			}
		}
		send(asha, Type.CALL_CAMBIO);
	}

	@Test
	@DisplayName("R-ROOM-11 in the middle of a game the host hands the role over: only the new host can start the next round")
	void r_room_11_newHostRunsTheNextRound() {
		startAndEndPeek();
		playToCambio();
		rooms.transferHost(asha.code(), asha.token(), ravi.playerId());

		assertRefused("NOT_HOST", asha, Type.NEXT_ROUND, null);
		send(ravi, Type.NEXT_ROUND);

		assertThat(roomState()).isEqualTo(RoomState.PLAYING);
		assertThat(view(asha).view().round()).isEqualTo(2);
	}

	@Test
	@DisplayName("R-ROOM-09 between rounds the host may change settings; the next round uses them, and the game ends as a lobby")
	void r_room_09_settingsApplyToTheNextRound() {
		startAndEndPeek();
		playToCambio();
		assertThat(roomState()).isEqualTo(RoomState.BETWEEN_ROUNDS);
		assertThat(view(ravi).view().lastRound().callerCorrect()).isTrue();
		assertThat(timer.liveCount()).as("nothing is timed between rounds").isZero();
		assertRefused("NOT_HOST", ravi, Type.NEXT_ROUND, null);

		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(null, null, 15, null, null, null, null, null, null));
		send(asha, Type.NEXT_ROUND);

		assertThat(roomState()).isEqualTo(RoomState.PLAYING);
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(15));
		assertThat(view(ravi).view().round()).isEqualTo(2);
		assertThat(view(ravi).view().reveals()).as("a fresh peek").hasSize(2);
	}

	@Test
	@DisplayName("R-SETUP-05 after the last round the room is a lobby again and the host can start a new game")
	void r_setup_05_newGameAfterTheLastRound() {
		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(1, null, null, null, null, null, null, null, null));
		startAndEndPeek();
		playToCambio();
		assertThat(game().phase()).isEqualTo(Phase.GAME_OVER);
		assertThat(roomState()).isEqualTo(RoomState.LOBBY);
		long versionBefore = view(asha).view().version();

		send(asha, Type.START_GAME);

		assertThat(game().phase()).isEqualTo(Phase.PEEK);
		assertThat(view(asha).view().version()).as("versions never go back").isGreaterThan(versionBefore);
	}

	// ---------- the lobby: removing someone (R-ROOM-10) ----------

	@Test
	@DisplayName("R-ROOM-10 the host removes someone in the lobby: they are out, their connection is cut, and their seat is gone")
	void r_room_10_hostRemovesSomeoneInTheLobby() {
		roomEvents.clear();

		send(asha, Type.HOST_REMOVE, new Payload(null, ravi.playerId(), null, null));

		assertThat(rooms.getRoom(asha.code()).players()).extracting(p -> p.name()).containsExactly("Asha", "Meena");
		RoomChanged left = roomEvents.stream().filter(e -> e.event().type().name().equals("PLAYER_LEFT")).findFirst().orElseThrow();
		assertThat(left.event().playerId()).isEqualTo(ravi.playerId());
		assertThat(left.endedSessions()).containsExactly("s-ravi");
		assertThatThrownBy(() -> send(ravi, Type.START_GAME)).hasMessage("INVALID_TOKEN");
	}

	@Test
	@DisplayName("R-ROOM-10 only the host can remove someone, and not themselves")
	void r_room_10_onlyTheHostRemoves() {
		assertRefused("NOT_HOST", ravi, Type.HOST_REMOVE, new Payload(null, meena.playerId(), null, null));
		assertRefused("VALIDATION_FAILED", asha, Type.HOST_REMOVE, new Payload(null, asha.playerId(), null, null));
		assertThat(rooms.getRoom(asha.code()).players()).hasSize(3);
	}

	// ---------- a player's connection drops (R-ROOM-04) ----------

	private void drop(RoomAccessResponse who) {
		rooms.disconnect(asha.code(), who.playerId(), "s-" + who.playerId().substring(2) + "-x");
	}

	private void dropRavi() {
		rooms.disconnect(asha.code(), ravi.playerId(), "s-ravi");
	}

	private void raviComesBack() {
		rooms.connect(asha.code(), ravi.token(), "s-ravi-2");
	}

	private long inSeconds(long seconds) {
		return clock.instant().plusSeconds(seconds).toEpochMilli();
	}

	/** Asha plays a turn so that it becomes Ravi's turn, with his turn timer running. */
	private void itIsRavisTurn() {
		startAndEndPeek();
		drawAndDiscard(asha);
		timer.running().fire();
		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());
	}

	@Test
	@DisplayName("R-ROOM-04 when someone's connection drops everyone gets a 60 second countdown, and the game carries on")
	void r_room_04_dropShowsACountdownToEveryone() {
		startAndEndPeek();
		String before = snapshot();

		dropRavi();

		for (RoomAccessResponse who : List.of(asha, ravi, meena)) {
			assertThat(view(who).absentUntilEpochMs()).containsOnlyKeys(ravi.playerId()).containsValue(inSeconds(60));
		}
		assertThat(snapshot()).as("nothing in the game changed").isEqualTo(before);
		assertThat(lastEvents()).isEmpty();
		assertThat(sent.get(sent.size() - 1).events().events()).isEmpty();
	}

	@Test
	@DisplayName("R-ROOM-04 coming back in time ends the countdown and nothing happened to the player")
	void r_room_04_backInTime() {
		startAndEndPeek();
		dropRavi();

		raviComesBack();

		assertThat(view(asha).absentUntilEpochMs()).isEmpty();
		assertThat(view(asha).view().seats().get(1).away()).isFalse();
		ManualTimer.Entry grace = timer.running();
		assertThat(timer.liveCount()).as("only the turn timer is left").isEqualTo(1);
		assertThat(grace.delay).isEqualTo(Duration.ofSeconds(60));
	}

	@Test
	@DisplayName("R-ROOM-04 the table waits for a dropped player's turn: no turn timer, no penalty card; when the countdown ends they are put away")
	void r_room_04_theTableWaitsThenPutsThemAway() {
		itIsRavisTurn();
		ManualTimer.Entry turnTimer = timer.running();

		dropRavi();

		assertThat(turnTimer.isCancelled()).as("the turn timer is stopped").isTrue();
		assertThat(timer.running().delay).as("the countdown is the only running timer").isEqualTo(Duration.ofSeconds(60));
		assertThat(view(asha).waitEndsAtEpochMs()).isNull();
		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());

		timer.running().fire();

		assertThat(lastEvents()).doesNotContain("PENALTY_CARD_DEALT").contains("PLAYER_MARKED_AWAY", "TURN_SKIPPED", "TURN_STARTED");
		assertThat(game().currentPlayer().playerId()).isEqualTo(meena.playerId());
		assertThat(view(asha).view().seats().get(1).away()).isTrue();
		assertThat(view(asha).view().seats().get(1).slots()).as("no penalty card").hasSize(5);
		assertThat(view(asha).absentUntilEpochMs()).isEmpty();
	}

	@Test
	@DisplayName("R-ROOM-04 a late turn timer cannot punish a player whose connection dropped")
	void r_room_04_lateTurnTimerDoesNothing() {
		itIsRavisTurn();
		ManualTimer.Entry turnTimer = timer.running();
		dropRavi();
		String before = snapshot();

		turnTimer.fire();

		assertThat(snapshot()).isEqualTo(before);
	}

	@Test
	@DisplayName("R-ROOM-04 coming back during their own turn starts the turn timer afresh")
	void r_room_04_backDuringTheirTurn() {
		itIsRavisTurn();
		ManualTimer.Entry oldTurnTimer = timer.running();
		dropRavi();

		raviComesBack();

		assertThat(timer.running()).isNotSameAs(oldTurnTimer);
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(60));
		assertThat(timer.liveCount()).isEqualTo(1);
		assertThat(view(ravi).waitEndsAtEpochMs()).isEqualTo(inSeconds(60));
		send(ravi, Type.DRAW_DECK);
	}

	@Test
	@DisplayName("R-ROOM-04 the countdown uses the host's setting, up to 10 minutes")
	void r_room_04_hostChoosesTheCountdown() {
		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(null, null, null, null, null, null, null, null, null, null, 90));
		startAndEndPeek();

		dropRavi();

		assertThat(view(asha).absentUntilEpochMs().get(ravi.playerId())).isEqualTo(inSeconds(90));
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(90));
	}

	@Test
	@DisplayName("R-ROOM-04 the host gives a dropped player another minute; the old countdown then does nothing")
	void r_room_04_hostGivesMoreTime() {
		itIsRavisTurn();
		dropRavi();
		ManualTimer.Entry oldCountdown = timer.running();
		clock.advance(Duration.ofSeconds(20));

		send(asha, Type.HOST_GIVE_TIME, new Payload(null, ravi.playerId(), null, null));

		assertThat(view(meena).absentUntilEpochMs().get(ravi.playerId())).isEqualTo(clock.instant().plusSeconds(40 + 60).toEpochMilli());
		assertThat(oldCountdown.isCancelled()).isTrue();
		String before = snapshot();
		oldCountdown.fire();
		assertThat(snapshot()).as("the replaced countdown is stale").isEqualTo(before);
		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());
		assertThat(timer.running().delay).isEqualTo(Duration.ofSeconds(100));

		timer.running().fire();
		assertThat(view(asha).view().seats().get(1).away()).isTrue();
	}

	@Test
	@DisplayName("R-ROOM-04 only the host can give time, and only to someone who is waiting to reconnect")
	void r_room_04_giveTimeIsChecked() {
		startAndEndPeek();
		dropRavi();

		assertRefused("NOT_HOST", meena, Type.HOST_GIVE_TIME, new Payload(null, ravi.playerId(), null, null));
		assertRefused("VALIDATION_FAILED", asha, Type.HOST_GIVE_TIME, new Payload(null, meena.playerId(), null, null));
		assertRefused("VALIDATION_FAILED", asha, Type.HOST_GIVE_TIME, new Payload(null, asha.playerId(), null, null));
	}

	@Test
	@DisplayName("R-ROOM-04 a player who is away can still come back by reconnecting, and the 10 minute removal is cancelled")
	void r_room_04_awayPlayerComesBack() {
		startAndEndPeek();
		dropRavi();
		timer.running().fire();
		ManualTimer.Entry removal = timer.running();
		assertThat(removal.delay).isEqualTo(Duration.ofMinutes(10));
		assertThat(view(asha).view().seats().get(1).away()).isTrue();

		raviComesBack();

		assertThat(view(asha).view().seats().get(1).away()).isFalse();
		assertThat(lastEvents()).containsExactly("PLAYER_RETURNED");
		assertThat(removal.isCancelled()).isTrue();
		String before = snapshot();
		removal.fire();
		assertThat(snapshot()).as("a late removal timer does nothing").isEqualTo(before);
	}

	@Test
	@DisplayName("R-ROOM-04 R-ROOM-08 away for 10 minutes means the player has left: cards under the draw pile, seat gone, the game goes on")
	void r_room_04_awayForTenMinutesMeansLeft() {
		startAndEndPeek();
		dropRavi();
		timer.running().fire();
		ManualTimer.Entry removal = timer.running();

		removal.fire();

		assertThat(rooms.getRoom(asha.code()).players()).extracting(p -> p.name()).containsExactly("Asha", "Meena");
		assertThat(view(asha).view().seats().get(1).left()).isTrue();
		assertThat(game().phase()).isNotEqualTo(Phase.GAME_OVER);
		assertThatThrownBy(() -> send(ravi, Type.DRAW_DECK)).hasMessage("INVALID_TOKEN");
		GameInvariants.assertCardsAccounted(game(), 26);
	}

	@Test
	@DisplayName("R-ROOM-04 someone who is not connected when the game starts gets the countdown too")
	void r_room_04_notConnectedAtTheStart() {
		RoomAccessResponse host = rooms.createRoom(new CreateRoomRequest("H", new SettingsRequest(2, null, null, null, null, null, null, null, null, "JOIN_ORDER")));
		RoomAccessResponse online = rooms.joinRoom(host.code(), new JoinRoomRequest("On"));
		RoomAccessResponse offline = rooms.joinRoom(host.code(), new JoinRoomRequest("Off"));
		rooms.connect(host.code(), host.token(), "h1");
		rooms.connect(host.code(), online.token(), "o1");
		factory.useDeck(DECK);

		games.handle(host.code(), host.playerId(), new CommandRequest("go", Type.START_GAME, null));

		assertThat(games.currentView(host.code(), host.playerId()).orElseThrow().absentUntilEpochMs()).containsOnlyKeys(offline.playerId());
	}

	@Test
	@DisplayName("R-ROOM-04 leaving while the countdown runs cancels it, and the game goes on without them")
	void r_room_04_leavingDuringTheCountdown() {
		startAndEndPeek();
		dropRavi();
		ManualTimer.Entry countdown = timer.running();

		rooms.leaveRoom(asha.code(), ravi.token());

		assertThat(countdown.isCancelled()).isTrue();
		assertThat(view(asha).absentUntilEpochMs()).isEmpty();
		assertThat(view(asha).view().seats().get(1).left()).isTrue();
	}

	@Test
	@DisplayName("R-ROOM-04 a dropped connection does not pause the stack window: it still closes, and then the table waits for the dropped player")
	void r_room_04_stackWindowIsNotPaused() {
		startAndEndPeek();
		drawAndDiscard(asha);
		ManualTimer.Entry window = timer.running();
		dropRavi();

		assertThat(window.isCancelled()).isFalse();
		window.fire();

		assertThat(game().currentPlayer().playerId()).isEqualTo(ravi.playerId());
		assertThat(view(asha).waitEndsAtEpochMs()).as("their turn waits for the countdown, not a turn timer").isNull();
	}

	@Test
	@DisplayName("R-TURN-09 stepping away puts me away at once with no penalty; I'm back brings me back")
	void r_turn_09_stepAwayAndBack() {
		itIsRavisTurn();

		send(ravi, Type.STEP_AWAY);

		assertThat(lastEvents()).containsExactly("PLAYER_MARKED_AWAY", "TURN_SKIPPED", "TURN_STARTED");
		assertThat(view(asha).view().seats().get(1).slots()).hasSize(5);
		assertThat(game().currentPlayer().playerId()).isEqualTo(meena.playerId());

		send(ravi, Type.I_AM_BACK);
		assertThat(view(asha).view().seats().get(1).away()).isFalse();
	}

	// ---------- seating ----------

	@Test
	@DisplayName("R-SETUP-07 with random seating the table is drawn at the start; everybody hears the order and the views follow it")
	void r_setup_07_randomSeatingReachesEveryone() {
		var shuffledSomewhere = false;
		for (int attempt = 0; attempt < 12 && !shuffledSomewhere; attempt++) {
			RoomAccessResponse host = rooms.createRoom(new CreateRoomRequest("Host" + attempt, new SettingsRequest(2, null, null, null, null, null, null, null, null, "RANDOM_START")));
			RoomAccessResponse second = rooms.joinRoom(host.code(), new JoinRoomRequest("B"));
			RoomAccessResponse third = rooms.joinRoom(host.code(), new JoinRoomRequest("C"));
			factory.useDeck(DECK);
			sent.clear();

			games.handle(host.code(), host.playerId(), new CommandRequest("start", Type.START_GAME, null));

			List<String> order = games.currentView(host.code(), host.playerId()).orElseThrow().view().seats().stream().map(s -> s.playerId()).toList();
			assertThat(order).containsExactlyInAnyOrder(host.playerId(), second.playerId(), third.playerId());
			assertThat(sent.get(0).events().events()).anyMatch(e -> e.type().equals("SEATS_SHUFFLED") && e.data().get("order").equals(String.join(",", order)));
			for (RoomAccessResponse who : List.of(host, second, third)) {
				assertThat(games.currentView(who.code(), who.playerId()).orElseThrow().view().seats().stream().map(s -> s.playerId()).toList()).isEqualTo(order);
			}
			shuffledSomewhere = !order.equals(List.of(host.playerId(), second.playerId(), third.playerId()));
		}
		assertThat(shuffledSomewhere).as("at least one of 12 starts seated players differently from the join order").isTrue();
	}

	@Test
	@DisplayName("R-SETUP-07 join order starts no shuffle event, and the host can switch to random every round between rounds")
	void r_setup_07_hostSwitchesSeatingBetweenRounds() {
		startAndEndPeek();
		assertThat(sent.stream().flatMap(c -> c.events().events().stream())).noneMatch(e -> e.type().equals("SEATS_SHUFFLED"));
		playToCambio();
		assertThat(roomState()).isEqualTo(RoomState.BETWEEN_ROUNDS);

		rooms.updateSettings(asha.code(), asha.token(), new SettingsRequest(null, null, null, null, null, null, null, null, null, "RANDOM_EACH_ROUND"));
		send(asha, Type.NEXT_ROUND);

		assertThat(sent.get(sent.size() - 1).events().events().stream().map(EventView::type)).containsExactly("SEATS_SHUFFLED", "ROUND_STARTED");
		assertThat(view(ravi).view().seats()).hasSize(3);
	}

	// ---------- log ----------

	@Test
	@DisplayName("H2 the action log names actions and results but never a card")
	void h2_actionLogHasNoCards() {
		startAndEndPeek();
		drawAndDiscard(asha);
		send(ravi, Type.STACK, new Payload(1, null, null, game().stackWindow().id()));
		assertThatThrownBy(() -> send(meena, Type.DRAW_DECK)).hasMessage("WRONG_PHASE");

		String log = games.actionLog(asha.code()).toString();

		assertThat(log).contains("action=STACK, slot=1, result=WRONG").contains("action=DRAW_DECK, slot=null, result=WRONG_PHASE")
				.contains("actor=timer, action=PEEK_TIME_UP");
		assertThat(log).doesNotContain("SPADES").doesNotContain("HEARTS").doesNotContain("DIAMONDS").doesNotContain(asha.token());
	}

	// ---------- reconnecting in each phase (step 4.2) ----------

	/** Ravi drops and comes back: what he is shown must be exactly what he was shown before. */
	private void assertRaviGetsTheSamePictureBack(Phase expected) {
		assertThat(game().phase()).isEqualTo(expected);
		var before = view(ravi).view();
		String state = snapshot();

		dropRavi();
		raviComesBack();

		// Only the message counter may differ: the browser uses it to drop older pictures.
		assertThat(view(ravi).view()).usingRecursiveComparison().ignoringFields("version").isEqualTo(before);
		assertThat(view(ravi).view().version()).as("never goes backwards").isGreaterThanOrEqualTo(before.version());
		assertThat(snapshot()).as("reconnecting changed nothing in the game").isEqualTo(state);
	}

	@Test
	@DisplayName("R-ROOM-04 reconnecting during the peek shows my two cards again until they are due to be hidden")
	void r_room_04_reconnectDuringPeek() {
		send(asha, Type.START_GAME);

		assertThat(view(ravi).view().reveals()).hasSize(2);
		assertRaviGetsTheSamePictureBack(Phase.PEEK);
	}

	@Test
	@DisplayName("R-ROOM-04 R-SEC-02 a reveal that has expired is not sent again on reconnect")
	void r_room_04_expiredRevealIsNotResent() {
		send(asha, Type.START_GAME);
		dropRavi();
		clock.advance(Duration.ofSeconds(9));

		raviComesBack();

		assertThat(view(ravi).view().reveals()).isEmpty();
	}

	@Test
	@DisplayName("R-ROOM-04 reconnecting on my own turn, before and after drawing")
	void r_room_04_reconnectOnMyTurn() {
		itIsRavisTurn();
		assertRaviGetsTheSamePictureBack(Phase.TURN_START);

		send(ravi, Type.DRAW_DECK);
		assertRaviGetsTheSamePictureBack(Phase.AWAITING_PLACEMENT);
	}

	@Test
	@DisplayName("R-ROOM-04 reconnecting during stack time and while holding a power")
	void r_room_04_reconnectDuringStackTimeAndPower() {
		itIsRavisTurn();
		drawAndDiscard(ravi);   // a Queen
		assertRaviGetsTheSamePictureBack(Phase.STACK_WINDOW);

		timer.running().fire();
		assertRaviGetsTheSamePictureBack(Phase.AWAITING_POWER);
	}

	@Test
	@DisplayName("R-ROOM-04 reconnecting while the round results are shown")
	void r_room_04_reconnectAtRoundEnd() {
		startAndEndPeek();
		// Cambio is allowed once everyone has had a turn.
		for (RoomAccessResponse who : List.of(asha, ravi, meena)) {
			drawAndDiscard(who);
			while (game().phase() != Phase.TURN_START) {
				timer.running().fire();
			}
		}
		send(asha, Type.CALL_CAMBIO);
		while (game().phase() != Phase.ROUND_OVER) {
			timer.running().fire();
		}

		assertRaviGetsTheSamePictureBack(Phase.ROUND_OVER);
	}
}
