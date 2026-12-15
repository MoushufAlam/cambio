package com.cambio.game.engine;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.cambio.game.engine.GameEvent.PeekEnded;
import com.cambio.game.engine.GameEvent.RoundScored;
import com.cambio.game.engine.GameEvent.RoundStarted;
import com.cambio.game.engine.GameEvent.SlotViewed;
import com.cambio.game.engine.GameEvent.SlotsSwapped;
import com.cambio.game.engine.GameEvent.StackWindowClosed;
import com.cambio.game.engine.GameEvent.TurnStarted;
import com.cambio.game.engine.GameEvent.WrongStackRevealed;

/** Turns "this player may see that card" facts into time-limited {@link Reveal}s. One job: who sees what, and until when. */
public final class RevealFactory {

	/** R-POWER-10: a card seen through a power stays visible for at most 10 seconds (owner, D-039). */
	static final Duration POWER_VIEW = Duration.ofSeconds(10);

	/** R-PEN-04: the wrong-stack card is shown to everyone for 3 seconds. */
	static final Duration WRONG_STACK_FLASH = Duration.ofSeconds(3);

	/** R-PEEK-01, R-PEEK-02: at the start of a round a player may see their own peek slots for the peek window. */
	public List<Reveal> forPeek(Game game, String playerId, Instant now) {
		PlayerState player = game.playerById(playerId);
		List<Reveal> reveals = new ArrayList<>();
		for (int index : Game.PEEK_SLOTS) {
			Slot slot = player.hand().slot(index);
			if (slot.isOccupied()) {
				reveals.add(new Reveal(playerId, playerId, index, slot.card().card(), now.plusSeconds(game.settings().peekSeconds())));
			}
		}
		return reveals;
	}

	/**
	 * The reveals still valid after these events: expired ones are dropped; private reveals (peek and
	 * power views) are dropped as soon as the peek or the turn is over, even if time is left (R-POWER-10);
	 * any reveal on a slot that was just swapped is dropped (it no longer describes what is there); and
	 * new ones are added. The wrong-stack flash is public and runs its own 3 seconds (R-PEN-04).
	 */
	public List<Reveal> update(Game game, List<Reveal> current, List<GameEvent> events, Instant now) {
		List<Reveal> kept = new ArrayList<>(current.stream().filter(r -> r.expiresAt().isAfter(now)).toList());
		for (GameEvent event : events) {
			if (event instanceof PeekEnded || event instanceof StackWindowClosed || event instanceof TurnStarted
					|| event instanceof RoundScored || event instanceof RoundStarted) {
				kept.removeIf(r -> r.viewerId() != null);
			}
			if (event instanceof SlotsSwapped swap) {
				kept.removeIf(r -> isSlot(r, swap.playerA(), swap.slotA()) || isSlot(r, swap.playerB(), swap.slotB()));
			}
		}
		kept.addAll(fromEvents(game, events, now));
		return kept;
	}

	private static boolean isSlot(Reveal reveal, String ownerId, int slot) {
		return reveal.ownerId().equals(ownerId) && reveal.slot() == slot;
	}

	/**
	 * Reveals created by events: a power view for the viewer alone (R-POWER-10: hidden when its time is up
	 * or the turn is over, whichever is first; the time is 10 seconds, D-039) and a wrong stack for everyone.
	 */
	public List<Reveal> fromEvents(Game game, List<GameEvent> events, Instant now) {
		List<Reveal> reveals = new ArrayList<>();
		for (GameEvent event : events) {
			if (event instanceof SlotViewed v) {
				reveals.add(new Reveal(v.viewerId(), v.ownerId(), v.slot(), v.card().card(), now.plus(POWER_VIEW)));
			} else if (event instanceof WrongStackRevealed w) {
				reveals.add(new Reveal(null, w.playerId(), w.slot(), w.card().card(), now.plus(WRONG_STACK_FLASH)));
			}
		}
		return reveals;
	}
}
