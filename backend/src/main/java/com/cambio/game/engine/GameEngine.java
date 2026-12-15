package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SwapDrawn;
import com.cambio.game.engine.Command.TakeDiscard;
import com.cambio.game.engine.GameEvent.DrawPileReshuffled;
import com.cambio.game.engine.GameEvent.DrawnCardRevealed;
import com.cambio.game.engine.GameEvent.DrewFromDeck;
import com.cambio.game.engine.GameEvent.HeldCardReleased;
import com.cambio.game.engine.GameEvent.PeekEnded;
import com.cambio.game.engine.GameEvent.PlayerMarkedAway;
import com.cambio.game.engine.GameEvent.PlayerReturned;
import com.cambio.game.engine.GameEvent.SkipReason;
import com.cambio.game.engine.GameEvent.SwappedIntoSlot;
import com.cambio.game.engine.GameEvent.ThrewDrawnCard;
import com.cambio.game.engine.GameEvent.TookDiscard;
import com.cambio.game.engine.GameEvent.TurnSkipped;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.IllegalCommandException.Reason;

/**
 * Applies commands to a game and says what happened. Every command is checked first and a refused
 * command throws {@link IllegalCommandException} without touching the state. The engine has no
 * timers: the service layer calls {@link #endPeek} and {@link #expireTurn} when its timers fire.
 */
public final class GameEngine {

	/** R-TURN-09: this many skipped turns in a row marks a player away. */
	static final int SKIPS_BEFORE_AWAY = 3;

	private final DeckShuffler shuffler;

	public GameEngine(RandomGenerator random) {
		this.shuffler = new DeckShuffler(random);
	}

	// ---------- peek ----------

	/** R-PEEK-05: the first turn starts only after the peek window has ended. */
	public List<GameEvent> endPeek(Game game) {
		requirePhase(game, Phase.PEEK);
		List<GameEvent> events = new ArrayList<>();
		events.add(new PeekEnded());
		game.setPhase(Phase.TURN_START);
		events.add(new TurnStarted(game.currentPlayer().playerId()));
		return events;
	}

	// ---------- player commands ----------

	public List<GameEvent> apply(Game game, Command command) {
		return switch (command) {
			case DrawFromDeck c -> drawFromDeck(game, c);
			case TakeDiscard c -> takeDiscard(game, c);
			case SwapDrawn c -> swapDrawn(game, c);
			case DiscardDrawn c -> discardDrawn(game, c);
		};
	}

	private List<GameEvent> drawFromDeck(Game game, DrawFromDeck command) {
		requireTurnAction(game, command, Phase.TURN_START);
		List<GameEvent> events = new ArrayList<>();
		CardInstance card = drawFromPile(game, events);
		game.hold(card, false);
		events.add(new DrewFromDeck(command.playerId()));
		events.add(new DrawnCardRevealed(command.playerId(), card));
		return events;
	}

	private List<GameEvent> takeDiscard(Game game, TakeDiscard command) {
		requireTurnAction(game, command, Phase.TURN_START);
		CardInstance card = game.takeDiscardTop();
		game.hold(card, true);
		return new ArrayList<>(List.of(new TookDiscard(command.playerId(), card)));
	}

	private List<GameEvent> swapDrawn(Game game, SwapDrawn command) {
		requireTurnAction(game, command, Phase.AWAITING_PLACEMENT);
		Slot slot = occupiedSlot(game.currentPlayer(), command.slot());
		CardInstance replaced = slot.card();
		slot.place(game.releaseHeldCard());
		game.putOnDiscard(replaced);
		List<GameEvent> events = new ArrayList<>();
		events.add(new SwappedIntoSlot(command.playerId(), command.slot(), replaced));
		finishTurn(game, events);
		return events;
	}

	private List<GameEvent> discardDrawn(Game game, DiscardDrawn command) {
		requireTurnAction(game, command, Phase.AWAITING_PLACEMENT);
		// R-TURN-04: a card taken from the discard pile cannot be put back.
		if (game.isHeldFromDiscard()) {
			throw new IllegalCommandException(Reason.CANNOT_THROW_TAKEN_DISCARD);
		}
		CardInstance card = game.releaseHeldCard();
		game.putOnDiscard(card);
		List<GameEvent> events = new ArrayList<>();
		events.add(new ThrewDrawnCard(command.playerId(), card));
		finishTurn(game, events);
		return events;
	}

	// ---------- timer callbacks (called by the service) ----------

	/** R-TURN-09: the turn timer ran out. The turn is skipped; three skips in a row mark the player away. */
	public List<GameEvent> expireTurn(Game game) {
		if (game.phase() != Phase.TURN_START && game.phase() != Phase.AWAITING_PLACEMENT) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
		PlayerState player = game.currentPlayer();
		List<GameEvent> events = new ArrayList<>();
		if (game.isHoldingCard()) {
			// Open question OQ-16: a held card goes face up on the discard pile and triggers no power.
			CardInstance card = game.releaseHeldCard();
			game.putOnDiscard(card);
			events.add(new HeldCardReleased(player.playerId(), card));
		}
		player.recordSkip();
		events.add(new TurnSkipped(player.playerId(), SkipReason.TIMEOUT));
		if (player.consecutiveSkips() >= SKIPS_BEFORE_AWAY && !player.isAway()) {
			player.markAway();
			events.add(new PlayerMarkedAway(player.playerId()));
		}
		startNextTurn(game, events);
		return events;
	}

	/** R-TURN-09: an away player acted again, so their turns count again. */
	public List<GameEvent> playerReturned(Game game, String playerId) {
		PlayerState player = game.playerById(playerId);
		if (player == null) {
			throw new IllegalCommandException(Reason.NOT_A_PLAYER);
		}
		player.markActive();
		return new ArrayList<>(List.of(new PlayerReturned(playerId)));
	}

	// ---------- checks ----------

	private static void requirePhase(Game game, Phase expected) {
		if (game.phase() != expected) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
	}

	/** Every turn action needs the right phase and the player whose turn it is (R-SEC-03). */
	private static void requireTurnAction(Game game, Command command, Phase expected) {
		if (game.playerById(command.playerId()) == null) {
			throw new IllegalCommandException(Reason.NOT_A_PLAYER);
		}
		requirePhase(game, expected);
		if (!game.currentPlayer().playerId().equals(command.playerId())) {
			throw new IllegalCommandException(Reason.NOT_YOUR_TURN);
		}
	}

	// R-TURN-08: a card can only be swapped into an occupied slot.
	private static Slot occupiedSlot(PlayerState player, int index) {
		if (index < 1 || index > player.hand().slots().size()) {
			throw new IllegalCommandException(Reason.NO_SUCH_SLOT);
		}
		Slot slot = player.hand().slot(index);
		if (!slot.isOccupied()) {
			throw new IllegalCommandException(Reason.SLOT_EMPTY);
		}
		return slot;
	}

	// ---------- draw pile and turn order ----------

	/** Takes the top draw card. R-DECK-02: if the pile is empty, the discard pile (minus its top) is reshuffled into it first. */
	private CardInstance drawFromPile(Game game, List<GameEvent> events) {
		if (game.drawPile().isEmpty()) {
			// R-DECK-03: nothing to reshuffle (every other card is in a hand), so drawing is unavailable.
			if (game.discardSize() <= 1) {
				throw new IllegalCommandException(Reason.DECK_EMPTY);
			}
			game.drawPile().refill(shuffler.shuffle(game.takeAllDiscardExceptTop()));
			events.add(new DrawPileReshuffled(game.drawPile().size()));
		}
		return game.drawPile().draw();
	}

	// R-TURN-06 (powers) and R-STACK-01 (stack window) hook in here in steps 1.5 and 1.6, before the turn passes.
	private void finishTurn(Game game, List<GameEvent> events) {
		game.currentPlayer().markActive();
		startNextTurn(game, events);
	}

	/** Passes the turn clockwise (R-SETUP-06). Away players are skipped automatically (R-TURN-09). */
	private void startNextTurn(Game game, List<GameEvent> events) {
		game.setPhase(Phase.TURN_START);
		for (int tried = 0; tried < game.players().size(); tried++) {
			game.advanceToNextPlayer();
			if (!game.currentPlayer().isAway()) {
				break;
			}
			events.add(new TurnSkipped(game.currentPlayer().playerId(), SkipReason.AWAY));
		}
		events.add(new TurnStarted(game.currentPlayer().playerId()));
	}
}
