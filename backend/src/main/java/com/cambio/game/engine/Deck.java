package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * A face-down pile of cards. Only the top card can be taken. There is deliberately no way to look at
 * the next card without drawing it, so no code path can leak what is coming.
 */
public final class Deck {

	private final List<CardInstance> cards;

	/** @param topFirst cards in order, index 0 is the top of the pile */
	public Deck(List<CardInstance> topFirst) {
		this.cards = new ArrayList<>(topFirst);
	}

	public int size() {
		return cards.size();
	}

	public boolean isEmpty() {
		return cards.isEmpty();
	}

	/** Removes and returns the top card. */
	public CardInstance draw() {
		if (cards.isEmpty()) {
			throw new IllegalStateException("The deck is empty");
		}
		return cards.remove(0);
	}

	/** Dev sandbox only (see {@link Rigging}): moves the first card of this rank to the top. False if there is none. */
	boolean moveToTop(Rank rank) {
		for (int i = 0; i < cards.size(); i++) {
			if (cards.get(i).card().rank() == rank) {
				cards.add(0, cards.remove(i));
				return true;
			}
		}
		return false;
	}

	/** Engine bookkeeping only (card-count checks). Never use this to build a view for a player. */
	List<CardInstance> cardsTopFirst() {
		return List.copyOf(cards);
	}

	/** A new round: the pile becomes exactly these cards. */
	void replaceAll(List<CardInstance> topFirst) {
		cards.clear();
		cards.addAll(topFirst);
	}

	/** R-ROOM-08: a leaving player's cards go under the draw pile. */
	void addToBottom(List<CardInstance> returned) {
		cards.addAll(returned);
	}

	/** R-DECK-02: the reshuffled discard cards become the new draw pile. Only valid while the pile is empty. */
	void refill(List<CardInstance> topFirst) {
		if (!cards.isEmpty()) {
			throw new IllegalStateException("Only an empty deck can be refilled");
		}
		cards.addAll(topFirst);
	}
}
