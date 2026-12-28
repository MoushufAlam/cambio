package com.cambio.game.engine;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.cambio.game.dto.CardView;
import com.cambio.game.dto.HeldCardView;
import com.cambio.game.dto.PendingPowerView;
import com.cambio.game.dto.PlayerView;
import com.cambio.game.dto.RevealView;
import com.cambio.game.dto.RoundResultView;
import com.cambio.game.dto.RoundResultView.PlayerResultView;
import com.cambio.game.dto.RoundResultView.RevealedSlotView;
import com.cambio.game.dto.ScoreView;
import com.cambio.game.dto.SeatView;
import com.cambio.game.dto.SlotState;
import com.cambio.game.dto.SlotView;
import com.cambio.game.dto.StackWindowView;
import com.cambio.game.dto.StandingView;

/**
 * Builds what one player may be told (R-SEC-01, R-SEC-02). The wire types cannot hold a hidden card
 * for a face-down slot; the only cards that get in are public ones and the viewer's own reveals and
 * held card. The clock is injected so expired reveals can be dropped without a real clock.
 */
public final class ViewProjector {

	private final Clock clock;

	public ViewProjector(Clock clock) {
		this.clock = clock;
	}

	public PlayerView viewFor(Game game, String viewerId, long version, List<Reveal> reveals) {
		Instant now = clock.instant();
		boolean roundFinished = game.phase() == Phase.ROUND_OVER || game.phase() == Phase.GAME_OVER;
		return new PlayerView(version, viewerId, game.phase().name(), game.roundNumber(),
				game.currentPlayer().playerId(), game.drawPile().size(), game.discardSize(), card(game.discardTop()),
				game.players().stream().map(ViewProjector::seat).toList(),
				game.players().stream().map(p -> new ScoreView(p.playerId(), p.cumulativeScore())).toList(),
				stackWindow(game), pendingPower(game), heldCard(game, viewerId), visibleReveals(reveals, viewerId, now),
				roundFinished && !game.roundHistory().isEmpty() ? roundResult(game.roundHistory().get(game.roundHistory().size() - 1)) : null,
				game.finalStandings() == null ? null
						: game.finalStandings().stream().map(s -> new StandingView(s.playerId(), s.cumulativeScore(), s.rank(), s.left(), s.winner())).toList(),
				allowedActions(game, viewerId));
	}

	/**
	 * The command types this viewer could send right now, so the page can show only buttons that make sense
	 * and never decides legality itself (H3). Host-only commands are not listed: the room knows the host.
	 */
	private static List<String> allowedActions(Game game, String viewerId) {
		PlayerState me = game.playerById(viewerId);
		if (me == null || me.hasLeft()) {
			return List.of();
		}
		List<String> actions = new ArrayList<>();
		boolean myTurn = game.currentPlayer().playerId().equals(viewerId);
		switch (game.phase()) {
			case TURN_START -> {
				if (myTurn) {
					if (!game.drawPile().isEmpty() || game.discardSize() > 1) {
						actions.add("DRAW_DECK");
					}
					if (game.discardSize() > 0) {
						actions.add("TAKE_DISCARD");
					}
					// R-CAMBIO-02: only after the minimum number of full circles.
					if (game.turnsPlayed() >= game.settings().minCircles() * game.remainingPlayers()) {
						actions.add("CALL_CAMBIO");
					}
					actions.add("SKIP_TURN");
				}
			}
			case AWAITING_PLACEMENT -> {
				if (myTurn) {
					actions.add("SWAP");
					// R-TURN-04: a taken discard is not thrown (no power); it can only be put back by skipping the turn.
					actions.add(game.isHeldFromDiscard() ? "SKIP_TURN" : "DISCARD");
				}
			}
			case AWAITING_POWER -> {
				if (game.pendingPower() != null && game.pendingPower().playerId().equals(viewerId)) {
					actions.add("USE_POWER");
					actions.add("SKIP_POWER");
				}
			}
			case STACK_WINDOW -> addStackIfPossible(game, me, actions);
			default -> {
			}
		}
		if (game.phase() != Phase.GAME_OVER) {
			actions.add(me.isAway() ? "I_AM_BACK" : "STEP_AWAY");
		}
		return actions;
	}

	private static SeatView seat(PlayerState player) {
		List<SlotView> slots = player.hand().slots().stream()
				.map(s -> new SlotView(s.index(), s.isOccupied() ? SlotState.FACE_DOWN : SlotState.EMPTY)).toList();
		return new SeatView(player.playerId(), player.hasLeft(), player.isAway(), slots);
	}

	/** A drawn card is its holder's secret. A card taken from the discard pile was public, so everyone keeps seeing it (D-072). */
	private static HeldCardView heldCard(Game game, String viewerId) {
		if (!game.isHoldingCard() || !(game.isHeldFromDiscard() || game.currentPlayer().playerId().equals(viewerId))) {
			return null;
		}
		return new HeldCardView(card(game.heldCard().card()), game.isHeldFromDiscard());
	}

	// R-STACK-01: anyone holding a card may stack while the window is open.
	private static void addStackIfPossible(Game game, PlayerState me, List<String> actions) {
		if (game.stackWindow() != null && game.stackWindow().stackable() && !me.hand().isEmpty()) {
			actions.add("STACK");
		}
	}

	// R-PEEK-03, R-PEN-04: a reveal reaches only the player it is for (or everyone), and never after it expired.
	private static List<RevealView> visibleReveals(List<Reveal> reveals, String viewerId, Instant now) {
		return reveals.stream()
				.filter(r -> r.viewerId() == null || r.viewerId().equals(viewerId))
				.filter(r -> r.expiresAt().isAfter(now))
				.map(r -> new RevealView(r.ownerId(), r.slot(), card(r.card()), r.expiresAt().toEpochMilli()))
				.toList();
	}

	private static StackWindowView stackWindow(Game game) {
		StackWindow window = game.stackWindow();
		return window == null ? null : new StackWindowView(window.id(), window.rank().name(), window.stackable());
	}

	private static PendingPowerView pendingPower(Game game) {
		PendingPower power = game.pendingPower();
		return power == null ? null : new PendingPowerView(power.rank().name(), power.playerId(), power.viewedPlayerId(), power.viewedSlot());
	}

	/** R-CAMBIO-04: the round result shows every hand; it exists only once the round is over. */
	static RoundResultView roundResult(RoundSummary summary) {
		List<PlayerResultView> players = summary.players().stream().map(p -> new PlayerResultView(p.playerId(), p.left(),
				p.slots().stream().map(s -> new RevealedSlotView(s.slot(), card(s.card()))).toList(),
				p.total(), p.adjustment(), p.roundScore(), p.cumulativeScore())).toList();
		return new RoundResultView(summary.roundNumber(), summary.callerId(), summary.cause().name(), summary.callerCorrect(), players);
	}

	static CardView card(CardInstance instance) {
		return instance == null ? null : card(instance.card());
	}

	static CardView card(Card card) {
		return new CardView(card.rank().name(), card.suit().name());
	}
}
