package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import com.cambio.game.engine.Command.AceSwap;
import com.cambio.game.engine.Command.CallCambio;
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
import com.cambio.game.engine.GameEvent.CambioCalled;
import com.cambio.game.engine.GameEvent.CardStacked;
import com.cambio.game.engine.GameEvent.DrawPileReshuffled;
import com.cambio.game.engine.GameEvent.DrawnCardRevealed;
import com.cambio.game.engine.GameEvent.DrewFromDeck;
import com.cambio.game.engine.GameEvent.GameEnded;
import com.cambio.game.engine.GameEvent.GameEndedTooFewPlayers;
import com.cambio.game.engine.GameEvent.HeldCardReleased;
import com.cambio.game.engine.GameEvent.PeekEnded;
import com.cambio.game.engine.GameEvent.PenaltyCardDealt;
import com.cambio.game.engine.GameEvent.PenaltyPointsGiven;
import com.cambio.game.engine.GameEvent.PlayerLeft;
import com.cambio.game.engine.GameEvent.PlayerMarkedAway;
import com.cambio.game.engine.GameEvent.PlayerReturned;
import com.cambio.game.engine.GameEvent.PowerSkipReason;
import com.cambio.game.engine.GameEvent.RoundEndedByEmptyHand;
import com.cambio.game.engine.GameEvent.RoundScored;
import com.cambio.game.engine.GameEvent.SeatsShuffled;
import com.cambio.game.engine.GameEvent.RoundStarted;
import com.cambio.game.engine.GameEvent.SkipReason;
import com.cambio.game.engine.GameEvent.StackWindowClosed;
import com.cambio.game.engine.GameEvent.StackWindowOpened;
import com.cambio.game.engine.GameEvent.LookTimeStarted;
import com.cambio.game.engine.GameEvent.SwappedIntoSlot;
import com.cambio.game.engine.GameEvent.ThrewDrawnCard;
import com.cambio.game.engine.GameEvent.TookDiscard;
import com.cambio.game.engine.GameEvent.TurnSkipped;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.GameEvent.WrongStackRevealed;
import com.cambio.game.engine.IllegalCommandException.Reason;
import com.cambio.game.engine.RoundSummary.Cause;

/**
 * Applies commands to a game and says what happened. Every command is checked first and a refused
 * command throws {@link IllegalCommandException} without touching the state. The engine has no
 * timers: the service layer calls {@link #endPeek}, {@link #expireTurn}, {@link #expirePower} and
 * {@link #closeStackWindow} when its timers fire.
 */
public final class GameEngine {

	/** R-TURN-09: this many skipped turns in a row marks a player away. */
	static final int SKIPS_BEFORE_AWAY = 3;

	private final DeckShuffler shuffler;
	private final PowerResolver powers = new PowerResolver();
	private final StackValidator stacks = new StackValidator();
	private final RoundScorer scorer = new RoundScorer();
	private final RandomGenerator random;

	public GameEngine(RandomGenerator random) {
		this.random = random;
		this.shuffler = new DeckShuffler(random);
	}

	// ---------- peek ----------

	/** R-PEEK-05: the first turn starts only after the peek window has ended. */
	public List<GameEvent> endPeek(Game game) {
		requirePhase(game, Phase.PEEK);
		List<GameEvent> events = new ArrayList<>();
		events.add(new PeekEnded());
		if (game.currentPlayer().isAway()) {
			events.add(new TurnSkipped(game.currentPlayer().playerId(), SkipReason.AWAY));
			startNextTurn(game, events);
			return events;
		}
		game.setPhase(Phase.TURN_START);
		events.add(new TurnStarted(game.currentPlayer().playerId()));
		return events;
	}

	// ---------- player commands ----------

	public List<GameEvent> apply(Game game, Command command) {
		return refillIfEmpty(game, carryOut(game, command));
	}

	private List<GameEvent> carryOut(Game game, Command command) {
		return switch (command) {
			case DrawFromDeck c -> drawFromDeck(game, c);
			case TakeDiscard c -> takeDiscard(game, c);
			case SwapDrawn c -> swapDrawn(game, c);
			case DiscardDrawn c -> discardDrawn(game, c);
			// D-071: a second stack time only when a card the player has seen may now be theirs to stack.
			case UseQueen c -> usePower(game, c, events -> powers.useQueen(game, c, events), this::finishAction);
			case UseJack c -> usePower(game, c, events -> powers.useJack(game, c, events), this::startLookTime);
			case UseAce c -> usePower(game, c, events -> powers.useAce(game, c, events), (g, e) -> { });
			case AceSwap c -> usePower(game, c, events -> powers.aceSwap(game, c, events), this::finishAction);
			case UseKing c -> usePower(game, c, events -> powers.useKing(game, c, events), this::passTurn);
			case SkipPower c -> usePower(game, c, events -> powers.skip(game, PowerSkipReason.SKIPPED, events), this::passTurn);
			case Stack c -> stack(game, c);
			case CallCambio c -> callCambio(game, c);
			case Command.PassTurn c -> skipTurn(game, c);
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
		Slot slot = game.currentPlayer().hand().requireOccupied(command.slot());
		CardInstance replaced = slot.card();
		slot.place(game.releaseHeldCard());
		game.putOnDiscard(replaced);
		List<GameEvent> events = new ArrayList<>();
		events.add(new SwappedIntoSlot(command.playerId(), command.slot(), replaced));
		afterNormalDiscard(game, replaced, events);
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
		afterNormalDiscard(game, card, events);
		return events;
	}

	/**
	 * R-TURN-10: the turn simply passes: no penalty, no power, no stack time. With a card taken from the discard
	 * pile it goes back first (a misclick, R-TURN-04); a card drawn from the draw pile has to be placed.
	 */
	private List<GameEvent> skipTurn(Game game, Command.PassTurn command) {
		boolean puttingBack = game.phase() == Phase.AWAITING_PLACEMENT && game.isHeldFromDiscard();
		requireTurnAction(game, command, puttingBack ? Phase.AWAITING_PLACEMENT : Phase.TURN_START);
		List<GameEvent> events = new ArrayList<>();
		dropHeldCard(game, events);
		events.add(new GameEvent.TurnPassed(command.playerId()));
		passTurn(game, events);
		return events;
	}

	/** R-CAMBIO-01 to R-CAMBIO-03: only the current player, only before taking a card, only after enough full circles. */
	private List<GameEvent> callCambio(Game game, CallCambio command) {
		requireTurnAction(game, command, Phase.TURN_START);
		if (game.turnsPlayed() < game.settings().minCircles() * game.remainingPlayers()) {
			throw new IllegalCommandException(Reason.CAMBIO_TOO_EARLY);
		}
		List<GameEvent> events = new ArrayList<>();
		events.add(new CambioCalled(command.playerId()));
		endRound(game, command.playerId(), Cause.CALLED, events);
		return events;
	}

	/** R-CAMBIO-03, R-CAMBIO-04: the round ends at once; hands are revealed, scored, and the game ends after the last round. */
	private void endRound(Game game, String callerId, Cause cause, List<GameEvent> events) {
		game.clearPower();
		game.clearStackWindow();
		RoundSummary summary = scorer.scoreRound(game, callerId, cause);
		game.recordRound(summary);
		game.setPhase(Phase.ROUND_OVER);
		events.add(new RoundScored(summary));
		if (game.roundNumber() >= game.settings().rounds()) {
			endGame(game, events);
		}
	}

	private void endGame(Game game, List<GameEvent> events) {
		game.setPhase(Phase.GAME_OVER);
		game.setFinalStandings(scorer.standings(game));
		events.add(new GameEnded(game.finalStandings()));
	}

	/** R-ROOM-09: like {@link #startNextRound(Game)}, with the settings the host chose between the rounds. */
	public List<GameEvent> startNextRound(Game game, GameSettings settings) {
		requirePhase(game, Phase.ROUND_OVER);
		game.setSettings(settings);
		return startNextRound(game);
	}

	/** R-SETUP-05, R-SETUP-06: deal the next round: fresh deck, starter one seat clockwise from the last starter. */
	public List<GameEvent> startNextRound(Game game) {
		requirePhase(game, Phase.ROUND_OVER);
		int starter = game.starterIndex();
		do {
			starter = (starter + 1) % game.players().size();
		} while (game.players().get(starter).hasLeft());
		List<GameEvent> events = new ArrayList<>();
		if (game.settings().seating() == Seating.RANDOM_EACH_ROUND) {
			// R-SETUP-07: the player who is next in line still starts; the seats around them are drawn again.
			PlayerState starting = game.players().get(starter);
			game.reseat(shuffler.shuffle(game.players()), starting);
			starter = game.starterIndex();
			events.add(new SeatsShuffled(game.players().stream().map(PlayerState::playerId).toList()));
		}
		game.resetForNextRound(starter);
		Deck deck = game.drawPile();
		deck.replaceAll(GameSetup.shuffledDeck(random));
		GameSetup.deal(game.players().stream().filter(p -> !p.hasLeft()).toList(), deck);
		game.putOnDiscard(deck.draw());
		events.add(new RoundStarted(game.roundNumber(), game.currentPlayer().playerId()));
		return events;
	}

	/** R-STACK-02 to R-STACK-06: any player may stack, as often as they like, while the window is open. */
	private List<GameEvent> stack(Game game, Stack command) {
		PlayerState player = requirePlayer(game, command.playerId());
		Slot slot = stacks.requireStackable(game, player, command);
		List<GameEvent> events = new ArrayList<>();
		if (player.isAway()) {
			player.markActive();
			events.add(new PlayerReturned(player.playerId()));
		}
		CardInstance card = slot.card();
		if (stacks.matches(game.stackWindow(), slot)) {
			// R-POWER-06: a stacked card never gives its power.
			slot.clear();
			game.putOnDiscard(card);
			events.add(new CardStacked(player.playerId(), slot.index(), card));
			if (player.hand().isEmpty() && game.emptiedHandPlayerId() == null) {
				game.setEmptiedHandPlayerId(player.playerId());
			}
		} else {
			// R-STACK-05: the card never leaves its slot.
			events.add(new WrongStackRevealed(player.playerId(), slot.index(), card));
			givePenalty(game, player, events);
		}
		return events;
	}

	/** A player leaving can take away what a running power needs; the power then ends like R-POWER-08. */
	private boolean endPowerIfItLostItsTarget(Game game, List<GameEvent> events) {
		if (game.phase() != Phase.AWAITING_POWER || powers.stillUsable(game)) {
			return false;
		}
		powers.skip(game, PowerSkipReason.NO_TARGET, events);
		passTurn(game, events);
		return true;
	}

	/** Runs one power action, then does what follows that power (Ace part one: nothing yet, the choice is still open). */
	private List<GameEvent> usePower(Game game, Command command, java.util.function.Consumer<List<GameEvent>> action,
			java.util.function.BiConsumer<Game, List<GameEvent>> then) {
		requireTurnAction(game, command, Phase.AWAITING_POWER);
		List<GameEvent> events = new ArrayList<>();
		action.accept(events);
		then.accept(game, events);
		return events;
	}

	// ---------- timer callbacks (called by the service) ----------

	/** R-POWER-05: the time to use a power ran out. This counts as skipping the power, not as a skipped turn. */
	public List<GameEvent> expirePower(Game game) {
		requirePhase(game, Phase.AWAITING_POWER);
		List<GameEvent> events = new ArrayList<>();
		powers.skip(game, PowerSkipReason.EXPIRED, events);
		passTurn(game, events);
		return events;
	}

	/** R-STACK-08: closes the window, then the next turn starts, or the round ends if a hand was emptied (R-STACK-11). */
	public List<GameEvent> closeStackWindow(Game game, long windowId) {
		if (game.stackWindow() == null || game.stackWindow().id() != windowId) {
			throw new IllegalCommandException(Reason.STALE_WINDOW);
		}
		game.clearStackWindow();
		List<GameEvent> events = new ArrayList<>();
		events.add(new StackWindowClosed(windowId));
		if (game.emptiedHandPlayerId() != null) {
			String emptier = game.emptiedHandPlayerId();
			events.add(new RoundEndedByEmptyHand(emptier));
			endRound(game, emptier, Cause.EMPTY_HAND, events);
		} else if (game.pendingPower() == null || !powers.unlock(game, events)) {
			startNextTurn(game, events);
		}
		return events;
	}

	/**
	 * R-TURN-09: the turn timer ran out. The turn is skipped and costs a penalty card; three skips in
	 * a row mark the player away.
	 */
	public List<GameEvent> expireTurn(Game game) {
		if (game.phase() != Phase.TURN_START && game.phase() != Phase.AWAITING_PLACEMENT) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
		PlayerState player = game.currentPlayer();
		List<GameEvent> events = new ArrayList<>();
		dropHeldCard(game, events);
		player.recordSkip();
		events.add(new TurnSkipped(player.playerId(), SkipReason.TIMEOUT));
		// Only reachable for an away player when everyone is away; they are not punished further.
		if (!player.isAway()) {
			givePenalty(game, player, events);
		}
		if (player.consecutiveSkips() >= SKIPS_BEFORE_AWAY && !player.isAway()) {
			player.markAway();
			events.add(new PlayerMarkedAway(player.playerId()));
		}
		startNextTurn(game, events);
		return refillIfEmpty(game, events);
	}

	/** OQ-16: a held card goes face up on the discard pile; it gives no power and opens no window. */
	private static void dropHeldCard(Game game, List<GameEvent> events) {
		if (game.isHoldingCard()) {
			CardInstance card = game.releaseHeldCard();
			game.putOnDiscard(card);
			events.add(new HeldCardReleased(game.currentPlayer().playerId(), card));
		}
	}

	/** R-ROOM-09: the host puts an absent player away at once. Their turn, if it is running, is skipped without a penalty card. */
	public List<GameEvent> putAway(Game game, String playerId) {
		PlayerState player = requirePlayer(game, playerId);
		List<GameEvent> events = new ArrayList<>();
		if (player.isAway()) {
			return events;
		}
		player.markAway();
		events.add(new PlayerMarkedAway(playerId));
		if (game.currentPlayer() != player) {
			return events;
		}
		switch (game.phase()) {
			case TURN_START, AWAITING_PLACEMENT -> {
				dropHeldCard(game, events);
				events.add(new TurnSkipped(playerId, SkipReason.AWAY));
				startNextTurn(game, events);
			}
			case AWAITING_POWER -> {
				powers.skip(game, PowerSkipReason.EXPIRED, events);
				startNextTurn(game, events);
			}
			default -> {
				// nothing is waiting for this player right now
			}
		}
		return refillIfEmpty(game, events);
	}

	/** R-TURN-09: an away player acted again, so their turns count again. */
	public List<GameEvent> playerReturned(Game game, String playerId) {
		requirePlayer(game, playerId).markActive();
		return new ArrayList<>(List.of(new PlayerReturned(playerId)));
	}

	/**
	 * R-ROOM-08: a player leaves for good. Their cards go face down under the draw pile (mixed, so
	 * nobody can follow a card they once saw) and the others play on.
	 */
	public List<GameEvent> playerLeft(Game game, String playerId) {
		PlayerState player = requirePlayer(game, playerId);
		boolean wasCurrent = game.currentPlayer() == player;
		List<CardInstance> returned = new ArrayList<>();
		for (Slot slot : player.hand().slots()) {
			if (slot.isOccupied()) {
				returned.add(slot.card());
				slot.clear();
			}
		}
		if (wasCurrent && game.isHoldingCard()) {
			boolean fromDiscard = game.isHeldFromDiscard();
			CardInstance held = game.releaseHeldCard();
			if (fromDiscard) {
				game.putOnDiscard(held);
			} else {
				returned.add(held);
			}
		}
		game.drawPile().addToBottom(shuffler.shuffle(returned));
		player.markLeft();
		if (playerId.equals(game.emptiedHandPlayerId())) {
			// Someone else may have emptied their hand in the same window.
			game.setEmptiedHandPlayerId(game.players().stream().filter(p -> !p.hasLeft() && p.hand().isEmpty())
					.map(PlayerState::playerId).findFirst().orElse(null));
		}
		List<GameEvent> events = new ArrayList<>();
		events.add(new PlayerLeft(playerId, returned.size()));
		continueWithout(game, wasCurrent, events);
		return events;
	}

	private void continueWithout(Game game, boolean wasCurrent, List<GameEvent> events) {
		if (game.phase() == Phase.GAME_OVER) {
			return;
		}
		if (game.remainingPlayers() < GameSetup.MIN_PLAYERS) {
			game.clearPower();
			game.clearStackWindow();
			events.add(new GameEndedTooFewPlayers());
			endGame(game, events);
			return;
		}
		// B-0001: the power's target left, so the power ends.
		if (endPowerIfItLostItsTarget(game, events)) {
			return;
		}
		if (!wasCurrent) {
			return;
		}
		switch (game.phase()) {
			case PEEK -> advanceToNextRemaining(game);
			case TURN_START, AWAITING_PLACEMENT -> startNextTurn(game, events);
			case AWAITING_POWER -> {
				// The others already had their stack time when the power card was thrown (D-071).
				game.clearPower();
				startNextTurn(game, events);
			}
			default -> {
				// STACK_WINDOW: closing it passes the turn on from this seat. ROUND_OVER: the next deal skips it.
			}
		}
	}

	// ---------- checks ----------

	private static void requirePhase(Game game, Phase expected) {
		if (game.phase() != expected) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
	}

	private static PlayerState requirePlayer(Game game, String playerId) {
		PlayerState player = game.playerById(playerId);
		if (player == null || player.hasLeft()) {
			throw new IllegalCommandException(Reason.NOT_A_PLAYER);
		}
		return player;
	}

	/** Every turn action needs the right phase and the player whose turn it is (R-SEC-03). */
	private static void requireTurnAction(Game game, Command command, Phase expected) {
		requirePlayer(game, command.playerId());
		requirePhase(game, expected);
		if (!game.currentPlayer().playerId().equals(command.playerId())) {
			throw new IllegalCommandException(Reason.NOT_YOUR_TURN);
		}
	}

	// ---------- draw pile and turn order ----------

	/**
	 * R-DECK-02: the draw pile never stays empty while there is something to refill it with. The moment its last
	 * card leaves, or as soon as a card lands under a new discard top, the cards under the top are shuffled into it.
	 */
	private List<GameEvent> refillIfEmpty(Game game, List<GameEvent> events) {
		boolean playing = game.phase() != Phase.ROUND_OVER && game.phase() != Phase.GAME_OVER;
		if (playing && game.drawPile().isEmpty() && game.discardSize() > 1) {
			game.drawPile().refill(shuffler.shuffle(game.takeAllDiscardExceptTop()));
			events.add(new DrawPileReshuffled(game.drawPile().size()));
		}
		return events;
	}

	/** Takes the top draw card. R-DECK-02: if the pile is empty, the discard pile (minus its top) is reshuffled into it first. */
	private CardInstance drawFromPile(Game game, List<GameEvent> events) {
		if (!canDraw(game)) {
			throw new IllegalCommandException(Reason.DECK_EMPTY);
		}
		if (game.drawPile().isEmpty()) {
			game.drawPile().refill(shuffler.shuffle(game.takeAllDiscardExceptTop()));
			events.add(new DrawPileReshuffled(game.drawPile().size()));
		}
		return game.drawPile().draw();
	}

	/** R-DECK-03: false when the draw pile is empty and there is nothing under the discard top to reshuffle. */
	private static boolean canDraw(Game game) {
		return !game.drawPile().isEmpty() || game.discardSize() > 1;
	}

	/** R-PEN-01: one unknown card as a new last slot; R-PEN-02: points when no card can be dealt. */
	private void givePenalty(Game game, PlayerState player, List<GameEvent> events) {
		if (canDraw(game)) {
			Slot slot = player.hand().append(drawFromPile(game, events));
			events.add(new PenaltyCardDealt(player.playerId(), slot.index()));
		} else {
			int points = game.settings().undealtPenaltyPoints();
			player.addPenaltyPoints(points);
			events.add(new PenaltyPointsGiven(player.playerId(), points));
		}
	}

	// R-TURN-06: a card put on the discard pile by a normal action gives its power, even a swapped-out unknown card.
	// R-STACK-08: stack time comes first. An owed power unlocks when it closes, and a second stack time follows the power.
	private void afterNormalDiscard(Game game, CardInstance discarded, List<GameEvent> events) {
		powers.queue(game, discarded, events);
		finishAction(game, events);
	}

	/** The current player has done their part of the turn; now everyone may stack. */
	private void finishAction(Game game, List<GameEvent> events) {
		game.currentPlayer().markActive();
		openStackWindow(game, events);
	}

	/** After a power that showed the player nothing they could stack, play simply goes on. */
	private void passTurn(Game game, List<GameEvent> events) {
		game.currentPlayer().markActive();
		startNextTurn(game, events);
	}

	/** R-POWER-10: the card a Jack showed is hidden when the turn ends, so the turn waits a moment, without stacking. */
	private void startLookTime(Game game, List<GameEvent> events) {
		game.currentPlayer().markActive();
		events.add(new LookTimeStarted(game.openStackWindow(false).id()));
	}

	private void openStackWindow(Game game, List<GameEvent> events) {
		StackWindow window = game.openStackWindow(true);
		events.add(new StackWindowOpened(window.id(), window.rank()));
	}

	/** Moves to the next seat whose player has not left (R-ROOM-08). */
	private static void advanceToNextRemaining(Game game) {
		do {
			game.advanceToNextPlayer();
		} while (game.currentPlayer().hasLeft());
	}

	/** Passes the turn clockwise (R-SETUP-06). Away players are skipped automatically (R-TURN-09). */
	private void startNextTurn(Game game, List<GameEvent> events) {
		game.setPhase(Phase.TURN_START);
		game.countTurn();
		for (int tried = 0; tried < game.remainingPlayers(); tried++) {
			advanceToNextRemaining(game);
			if (!game.currentPlayer().isAway()) {
				break;
			}
			game.countTurn();
			events.add(new TurnSkipped(game.currentPlayer().playerId(), SkipReason.AWAY));
		}
		events.add(new TurnStarted(game.currentPlayer().playerId()));
	}
}
