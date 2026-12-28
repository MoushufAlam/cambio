package com.cambio.game.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.cambio.common.exception.ValidationFailedException;
import com.cambio.game.dto.CardView;
import com.cambio.game.dto.SandboxCards;
import com.cambio.game.dto.SandboxRequest;
import com.cambio.game.dto.SandboxResponse;
import com.cambio.game.dto.SandboxResponse.Seat;
import com.cambio.game.engine.Card;
import com.cambio.game.engine.GameEngine;
import com.cambio.game.engine.GameSettings;
import com.cambio.game.engine.InvalidGameSetupException;
import com.cambio.game.engine.Rank;
import com.cambio.game.engine.Rigging;
import com.cambio.game.engine.Seating;
import com.cambio.game.engine.Slot;
import com.cambio.game.engine.Suit;
import com.cambio.game.model.GameSession;
import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.service.RoomService;

/** Makes rooms with chosen cards and frozen timers, for testing the rules by hand. Does not exist in prod. */
@Service
@Profile({"dev", "test"})
public class SandboxService {

	private static final int DEFAULT_ROUNDS = 5;

	private final RoomService rooms;
	private final GameService games;

	SandboxService(RoomService rooms, GameService games) {
		this.rooms = rooms;
		this.games = games;
	}

	public SandboxResponse create(SandboxRequest request) {
		// Parse and deal before any room exists, so a bad pick leaves nothing behind.
		List<List<Card>> hands = request.hands().stream()
				.map(hand -> hand.stream().map(SandboxService::parse).toList()).toList();
		Card discardTop = parse(request.discardTop());
		List<Card> drawPile = request.drawPile() == null ? null : request.drawPile().stream().map(SandboxService::parse).toList();
		int rounds = request.rounds() == null ? DEFAULT_ROUNDS : request.rounds();
		List<String> placeholders = new ArrayList<>();
		for (int i = 0; i < hands.size(); i++) {
			placeholders.add("check" + i);
		}
		deal(placeholders, hands, discardTop, drawPile, rounds);

		Room room = seatPlayers(hands.size(), rounds);
		List<Seat> seats = room.seats();
		String code = room.code();
		List<String> ids = seats.stream().map(Seat::playerId).toList();
		Map<String, String> names = new LinkedHashMap<>();
		seats.forEach(s -> names.put(s.playerId(), s.name()));
		games.installSandbox(code, new GameSession(new GameEngine(new SplittableRandom()), deal(ids, hands, discardTop, drawPile, rounds), names));
		return new SandboxResponse(code, seats);
	}

	/** Every hand, face up. Refused for a normal room: only a sandbox can be looked into. */
	public SandboxCards cards(String code) {
		return games.withSandboxGame(code, game -> {
			Map<String, List<SandboxCards.Held>> hands = new LinkedHashMap<>();
			game.players().forEach(player -> hands.put(player.playerId(), player.hand().slots().stream()
					.filter(Slot::isOccupied)
					.map(slot -> new SandboxCards.Held(slot.index(),
							new CardView(slot.card().card().rank().name(), slot.card().card().suit().name())))
					.toList()));
			return new SandboxCards(hands);
		});
	}

	public void timeUp(String code) {
		games.sandboxTimeUp(code);
	}

	public void nextCard(String code, String rank) {
		Rank wanted = parseRank(rank);
		boolean found = games.withSandboxGame(code, game -> Rigging.putOnTop(game, wanted));
		if (!found) {
			throw new ValidationFailedException("there is no " + wanted + " left in the draw pile");
		}
	}

	private record Room(String code, List<Seat> seats) {
	}

	private Room seatPlayers(int count, int rounds) {
		SettingsRequest settings = new SettingsRequest(rounds, null, null, null, null, 0, null, null, null, Seating.JOIN_ORDER.name());
		RoomAccessResponse host = rooms.createRoom(new CreateRoomRequest("Player 1", settings));
		List<Seat> seats = new ArrayList<>();
		seats.add(new Seat("Player 1", host.playerId(), host.token()));
		for (int i = 2; i <= count; i++) {
			RoomAccessResponse joined = rooms.joinRoom(host.code(), new JoinRoomRequest("Player " + i));
			seats.add(new Seat("Player " + i, joined.playerId(), joined.token()));
		}
		return new Room(host.code(), seats);
	}

	private static com.cambio.game.engine.Game deal(List<String> ids, List<List<Card>> hands, Card discardTop,
			List<Card> drawPile, int rounds) {
		try {
			return Rigging.deal(ids, GameSettings.defaults(rounds), hands, discardTop, drawPile, new SplittableRandom());
		} catch (InvalidGameSetupException bad) {
			throw new ValidationFailedException(bad.getMessage());
		}
	}

	private static Card parse(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		String[] parts = text.split("_");
		try {
			return new Card(Rank.valueOf(parts[0]), Suit.valueOf(parts[1]));
		} catch (IllegalArgumentException | ArrayIndexOutOfBoundsException bad) {
			throw new ValidationFailedException("not a card: " + text);
		}
	}

	private static Rank parseRank(String text) {
		try {
			return Rank.valueOf(text);
		} catch (IllegalArgumentException | NullPointerException bad) {
			throw new ValidationFailedException("not a rank: " + text);
		}
	}
}
