package com.cambio.game.engine;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.json.JsonMapper;

/**
 * Fuzz-time leak check (H2). After every action it writes each player's view and events as JSON and
 * checks that every card in that JSON is one the player may know: the discard top, their own held card,
 * a card they were shown (privately or publicly) in the last 12 steps, their own peek, or a hand that the
 * finished round's result revealed. It keeps its own record of who was shown what, from the raw events.
 */
final class LeakAuditor {

	private static final Pattern CARD = Pattern.compile("\"rank\":\"([A-Z]+)\",\"suit\":\"([A-Z]+)\"");
	private static final int KNOWN_FOR_STEPS = 12;

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
	private final ViewProjector views = new ViewProjector(clock);
	private final EventProjector eventViews = new EventProjector();
	private final RevealFactory revealFactory = new RevealFactory();
	private final JsonMapper json = JsonMapper.builder().build();
	private final Map<String, Map<Card, Integer>> shown = new HashMap<>();
	private List<Reveal> active = new ArrayList<>();
	private int step;
	private long version;

	/** A round was dealt: every player may look at their own peek slots. */
	void roundDealt(Game game) {
		for (PlayerState player : game.players()) {
			if (player.hasLeft()) {
				continue;
			}
			active.addAll(revealFactory.forPeek(game, player.playerId(), clock.instant()));
			for (Reveal reveal : revealFactory.forPeek(game, player.playerId(), clock.instant())) {
				shown.computeIfAbsent(player.playerId(), k -> new HashMap<>()).put(reveal.card(), step);
			}
		}
	}

	void afterAction(Game game, List<GameEvent> events) throws Exception {
		step++;
		clock.advance(Duration.ofSeconds(1));
		for (GameEvent event : events) {
			Card card = cardIn(event);
			if (card == null) {
				continue;
			}
			for (PlayerState player : game.players()) {
				if (event.visibleOnlyTo().isEmpty() || event.visibleOnlyTo().get().equals(player.playerId())) {
					shown.computeIfAbsent(player.playerId(), k -> new HashMap<>()).put(card, step);
				}
			}
		}
		active = revealFactory.update(game, active, events, clock.instant());
		version++;
		for (PlayerState viewer : game.players()) {
			audit(game, viewer.playerId(), events);
		}
	}

	private void audit(Game game, String viewerId, List<GameEvent> events) throws Exception {
		String text = json.writeValueAsString(views.viewFor(game, viewerId, version, active)) + "\n"
				+ json.writeValueAsString(eventViews.project(events, viewerId));
		Set<Card> allowed = new HashSet<>();
		if (game.discardTop() != null) {
			allowed.add(game.discardTop().card());
		}
		if (game.isHoldingCard() && game.currentPlayer().playerId().equals(viewerId)) {
			allowed.add(game.heldCard().card());
		}
		shown.getOrDefault(viewerId, Map.of()).forEach((card, at) -> {
			if (step - at <= KNOWN_FOR_STEPS) {
				allowed.add(card);
			}
		});
		if ((game.phase() == Phase.ROUND_OVER || game.phase() == Phase.GAME_OVER) && !game.roundHistory().isEmpty()) {
			// R-CAMBIO-04: exactly the hands the last round result revealed, even if someone left afterwards.
			game.roundHistory().get(game.roundHistory().size() - 1).players()
					.forEach(p -> p.slots().forEach(s -> allowed.add(s.card())));
		}
		Matcher matcher = CARD.matcher(text);
		while (matcher.find()) {
			Card found = new Card(Rank.valueOf(matcher.group(1)), Suit.valueOf(matcher.group(2)));
			if (!allowed.contains(found)) {
				throw new IllegalStateException("LEAK: " + viewerId + " was sent the " + CardText.of(found) + " in phase " + game.phase());
			}
		}
	}

	/** The card an event shows, if it shows one. */
	private static Card cardIn(GameEvent event) {
		return switch (event) {
			case GameEvent.DrawnCardRevealed e -> e.card().card();
			case GameEvent.TookDiscard e -> e.card().card();
			case GameEvent.SwappedIntoSlot e -> e.replacedCard().card();
			case GameEvent.ThrewDrawnCard e -> e.card().card();
			case GameEvent.HeldCardReleased e -> e.card().card();
			case GameEvent.SlotViewed e -> e.card().card();
			case GameEvent.CardStacked e -> e.card().card();
			case GameEvent.WrongStackRevealed e -> e.card().card();
			default -> null;
		};
	}
}
