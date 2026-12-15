package com.cambio.game.engine;

import java.time.Instant;

/**
 * A card someone may see until {@code expiresAt}. The service keeps the active ones for each game; the
 * projector includes only those that have not expired.
 *
 * @param viewerId who may see it, or null when everyone may (R-PEN-03)
 * @param ownerId  whose hand the card is in
 */
public record Reveal(String viewerId, String ownerId, int slot, Card card, Instant expiresAt) {

	/** H2: the default record text would print the card; logs must never show it. */
	@Override
	public String toString() {
		return "Reveal[viewer=" + viewerId + ", owner=" + ownerId + ", slot=" + slot + "]";
	}
}
