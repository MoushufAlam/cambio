package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The whole state of one game: players in seat order, the two piles, the settings and whose turn
 * it is. Only the engine changes it; everything outside reads it.
 */
public final class Game {

	/** OQ-01 / R-PEEK-02: the two slots every player may look at when a round starts. */
	public static final List<Integer> PEEK_SLOTS = List.of(1, 2);

	private GameSettings settings;
	private List<PlayerState> players;
	private final Deck drawPile;
	private final List<CardInstance> discardPile = new ArrayList<>();
	private int roundNumber = 1;
	private int currentPlayerIndex;
	private Phase phase = Phase.PEEK;
	private CardInstance heldCard;
	private boolean heldFromDiscard;
	private PendingPower pendingPower;
	private StackWindow stackWindow;
	private long lastWindowId;
	private String emptiedHandPlayerId;
	private int turnsPlayed;
	private int starterIndex;
	private final List<RoundSummary> roundHistory = new ArrayList<>();
	private List<Standing> finalStandings;

	Game(GameSettings settings, List<PlayerState> players, Deck drawPile, int starterIndex) {
		this.settings = settings;
		this.players = List.copyOf(players);
		this.drawPile = drawPile;
		this.currentPlayerIndex = starterIndex;
		this.starterIndex = starterIndex;
	}

	/** R-SCORE-06: every finished round, oldest first, with each round score and the cumulative score. */
	public List<RoundSummary> roundHistory() {
		return Collections.unmodifiableList(roundHistory);
	}

	/** R-SCORE-05: the final ranking once the game is over, else null. */
	public List<Standing> finalStandings() {
		return finalStandings;
	}

	void recordRound(RoundSummary summary) {
		roundHistory.add(summary);
	}

	void setFinalStandings(List<Standing> standings) {
		this.finalStandings = standings;
	}

	/** R-CAMBIO-02: how many turns have ended this round, counting skipped ones. */
	public int turnsPlayed() {
		return turnsPlayed;
	}

	void countTurn() {
		turnsPlayed++;
	}

	int starterIndex() {
		return starterIndex;
	}

	/** Clears everything that belongs to one round and starts the next one at the given seat. */
	void resetForNextRound(int newStarterIndex) {
		roundNumber++;
		discardPile.clear();
		heldCard = null;
		heldFromDiscard = false;
		pendingPower = null;
		stackWindow = null;
		emptiedHandPlayerId = null;
		turnsPlayed = 0;
		starterIndex = newStarterIndex;
		currentPlayerIndex = newStarterIndex;
		phase = Phase.PEEK;
		players.forEach(PlayerState::resetForNewRound);
	}

	public GameSettings settings() {
		return settings;
	}

	/** R-SETUP-07: new seat order for the next round; the given player is the one who starts it. */
	void reseat(List<PlayerState> newOrder, PlayerState starter) {
		this.players = List.copyOf(newOrder);
		this.starterIndex = players.indexOf(starter);
		this.currentPlayerIndex = starterIndex;
	}

	void setSettings(GameSettings settings) {
		this.settings = settings;
	}

	/**
	 * Names the wait that is running now (this peek, this turn, this power, this stack window), or null if
	 * none is. A timer started for one wait must do nothing once this has changed.
	 */
	public String waitId() {
		return switch (phase) {
			case PEEK -> "PEEK:" + roundNumber;
			case TURN_START, AWAITING_PLACEMENT -> "TURN:" + roundNumber + ":" + turnsPlayed;
			case AWAITING_POWER -> "POWER:" + roundNumber + ":" + turnsPlayed;
			case STACK_WINDOW -> "WINDOW:" + stackWindow.id();
			case ROUND_OVER, GAME_OVER -> null;
		};
	}

	/** Players in seat order; turns go clockwise, which is increasing list position (R-SETUP-06). */
	public List<PlayerState> players() {
		return players;
	}

	public Deck drawPile() {
		return drawPile;
	}

	/** R-DECK-01: everyone can see the top of the discard pile. Null if the pile is empty. */
	public CardInstance discardTop() {
		return discardPile.isEmpty() ? null : discardPile.get(discardPile.size() - 1);
	}

	public int discardSize() {
		return discardPile.size();
	}

	public int roundNumber() {
		return roundNumber;
	}

	public PlayerState currentPlayer() {
		return players.get(currentPlayerIndex);
	}

	public Phase phase() {
		return phase;
	}

	/** True while the current player holds a card they took and have not placed yet. */
	public boolean isHoldingCard() {
		return heldCard != null;
	}

	/** The power the current player may use now, or null. */
	public PendingPower pendingPower() {
		return pendingPower;
	}

	/** The open stack window, or null. */
	public StackWindow stackWindow() {
		return stackWindow;
	}

	/** R-CAMBIO-06: the first player to empty their hand this round, or null. */
	public String emptiedHandPlayerId() {
		return emptiedHandPlayerId;
	}

	void setEmptiedHandPlayerId(String playerId) {
		this.emptiedHandPlayerId = playerId;
	}

	/** Opens the window that runs after the player's part of the turn is done. */
	StackWindow openStackWindow() {
		this.phase = Phase.STACK_WINDOW;
		return newStackWindow();
	}

	/** R-STACK-08: opens a window for the rank on top of the discard pile and leaves the phase alone, so a power can run beside it. */
	StackWindow newStackWindow() {
		this.stackWindow = new StackWindow(++lastWindowId, discardTop().card().rank());
		return stackWindow;
	}

	void clearStackWindow() {
		this.stackWindow = null;
	}

	/** Players still in the game (R-ROOM-08). */
	long remainingPlayers() {
		return players.stream().filter(p -> !p.hasLeft()).count();
	}

	void startPower(PendingPower power) {
		this.pendingPower = power;
		this.phase = Phase.AWAITING_POWER;
	}

	void updatePower(PendingPower power) {
		this.pendingPower = power;
	}

	void clearPower() {
		this.pendingPower = null;
	}

	PlayerState playerById(String playerId) {
		return players.stream().filter(p -> p.playerId().equals(playerId)).findFirst().orElse(null);
	}

	/** H2: the held card is private to its holder; only the engine reads it. */
	CardInstance heldCard() {
		return heldCard;
	}

	boolean isHeldFromDiscard() {
		return heldFromDiscard;
	}

	void hold(CardInstance card, boolean fromDiscard) {
		this.heldCard = card;
		this.heldFromDiscard = fromDiscard;
		this.phase = Phase.AWAITING_PLACEMENT;
	}

	/** Gives up the held card and returns it. */
	CardInstance releaseHeldCard() {
		CardInstance card = heldCard;
		heldCard = null;
		heldFromDiscard = false;
		return card;
	}

	void setPhase(Phase phase) {
		this.phase = phase;
	}

	/** R-SETUP-06: turns go clockwise, so the next seat is the next list position, wrapping round. */
	void advanceToNextPlayer() {
		currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
	}

	void putOnDiscard(CardInstance card) {
		discardPile.add(card);
	}

	/** Removes and returns the top discard card. */
	CardInstance takeDiscardTop() {
		return discardPile.remove(discardPile.size() - 1);
	}

	/** R-DECK-02: removes every discard card except the top one and returns them (bottom first). */
	List<CardInstance> takeAllDiscardExceptTop() {
		List<CardInstance> underTop = new ArrayList<>(discardPile.subList(0, discardPile.size() - 1));
		CardInstance top = discardTop();
		discardPile.clear();
		discardPile.add(top);
		return underTop;
	}

	/** Engine bookkeeping only (card-count checks). Never use this to build a view for a player. */
	List<CardInstance> discardCardsBottomFirst() {
		return Collections.unmodifiableList(discardPile);
	}
}
