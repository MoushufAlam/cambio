package com.cambio.game.engine;

import java.util.List;

import com.cambio.game.engine.Command.AceSwap;
import com.cambio.game.engine.Command.UseAce;
import com.cambio.game.engine.Command.UseJack;
import com.cambio.game.engine.Command.UseKing;
import com.cambio.game.engine.Command.UseQueen;
import com.cambio.game.engine.GameEvent.PowerSkipReason;
import com.cambio.game.engine.GameEvent.PowerSkipped;
import com.cambio.game.engine.GameEvent.PowerStarted;
import com.cambio.game.engine.GameEvent.SlotLookedAt;
import com.cambio.game.engine.GameEvent.SlotViewed;
import com.cambio.game.engine.GameEvent.SlotsSwapped;
import com.cambio.game.engine.IllegalCommandException.Reason;

/**
 * Carries out the four powers (RULES.md section 6). The engine checks phase and turn first; this
 * class checks that the command fits the waiting power and that targets are valid. What a viewer sees
 * goes only into an event addressed to that viewer (H2); swaps are announced without cards (R-POWER-07).
 */
final class PowerResolver {

	/** R-TURN-06: if a card just thrown by a normal action has a power, owes that power to the player. It stays locked for now. */
	void queue(Game game, CardInstance thrown, List<GameEvent> events) {
		Rank rank = thrown.card().rank();
		if (rank != Rank.ACE && rank != Rank.JACK && rank != Rank.QUEEN && rank != Rank.KING) {
			return;
		}
		PlayerState actor = game.currentPlayer();
		if (!hasTarget(game, actor, rank)) {
			// R-POWER-08: nothing to target, so the power is skipped automatically.
			events.add(new PowerSkipped(actor.playerId(), rank, PowerSkipReason.NO_TARGET));
			return;
		}
		game.queuePower(PendingPower.of(rank, actor.playerId()));
	}

	/**
	 * R-STACK-08: the stack time is over, so the owed power unlocks if it is still possible. False if the
	 * player went away or left, or nothing is left to target; the power is then gone.
	 */
	boolean unlock(Game game, List<GameEvent> events) {
		PlayerState actor = game.currentPlayer();
		Rank rank = game.pendingPower().rank();
		if (actor.hasLeft() || actor.isAway() || !stillUsable(game)) {
			skip(game, PowerSkipReason.NO_TARGET, events);
			return false;
		}
		game.setPhase(Phase.AWAITING_POWER);
		events.add(new PowerStarted(actor.playerId(), rank));
		return true;
	}

	/** R-POWER-03 Queen: view one of your own occupied slots. */
	void useQueen(Game game, UseQueen command, List<GameEvent> events) {
		requirePower(game, Rank.QUEEN);
		PlayerState actor = game.currentPlayer();
		Slot slot = actor.hand().requireOccupied(command.slot());
		view(actor, actor, slot, events);
		game.clearPower();
	}

	/** R-POWER-04 Jack: view one occupied slot of an opponent. */
	void useJack(Game game, UseJack command, List<GameEvent> events) {
		requirePower(game, Rank.JACK);
		PlayerState actor = game.currentPlayer();
		PlayerState target = opponent(game, actor, command.targetPlayerId());
		Slot slot = target.hand().requireOccupied(command.slot());
		view(actor, target, slot, events);
		game.clearPower();
	}

	/** R-POWER-01 Ace, part one: view an opponent's slot. The power stays open so the player can decide on the swap. */
	void useAce(Game game, UseAce command, List<GameEvent> events) {
		PendingPower power = requirePower(game, Rank.ACE);
		if (power.hasViewed()) {
			throw new IllegalCommandException(Reason.WRONG_POWER);
		}
		PlayerState actor = game.currentPlayer();
		PlayerState target = opponent(game, actor, command.targetPlayerId());
		Slot slot = target.hand().requireOccupied(command.slot());
		view(actor, target, slot, events);
		game.updatePower(power.withViewed(target.playerId(), slot.index()));
	}

	/** R-POWER-01 Ace, part two: swap the viewed slot with one of your own occupied slots. Both cards stay face down. */
	void aceSwap(Game game, AceSwap command, List<GameEvent> events) {
		PendingPower power = requirePower(game, Rank.ACE);
		if (!power.hasViewed()) {
			throw new IllegalCommandException(Reason.WRONG_POWER);
		}
		PlayerState actor = game.currentPlayer();
		Slot own = actor.hand().requireOccupied(command.ownSlot());
		PlayerState target = game.playerById(power.viewedPlayerId());
		Slot theirs = target.hand().requireOccupied(power.viewedSlot());
		swap(own, theirs);
		events.add(new SlotsSwapped(actor.playerId(), own.index(), target.playerId(), theirs.index()));
		game.clearPower();
	}

	/** R-POWER-02 King: blind swap one of your occupied slots with an opponent's occupied slot (OQ-06). */
	void useKing(Game game, UseKing command, List<GameEvent> events) {
		requirePower(game, Rank.KING);
		PlayerState actor = game.currentPlayer();
		PlayerState target = opponent(game, actor, command.targetPlayerId());
		Slot own = actor.hand().requireOccupied(command.ownSlot());
		Slot theirs = target.hand().requireOccupied(command.targetSlot());
		swap(own, theirs);
		events.add(new SlotsSwapped(actor.playerId(), own.index(), target.playerId(), theirs.index()));
		game.clearPower();
	}

	/** The player gives the power up (OQ-08) or the time runs out (R-POWER-05). */
	void skip(Game game, PowerSkipReason reason, List<GameEvent> events) {
		PendingPower power = game.pendingPower();
		events.add(new PowerSkipped(power.playerId(), power.rank(), reason));
		game.clearPower();
	}

	/**
	 * False when the waiting power can no longer be used because a player left: an Ace whose viewed
	 * slot is gone, or any power with no target left (R-POWER-08).
	 */
	boolean stillUsable(Game game) {
		PendingPower power = game.pendingPower();
		PlayerState actor = game.currentPlayer();
		if (power.rank() == Rank.ACE && power.hasViewed()) {
			PlayerState viewed = game.playerById(power.viewedPlayerId());
			return !viewed.hasLeft() && viewed.hand().slot(power.viewedSlot()).isOccupied() && hasOccupiedSlot(actor);
		}
		return hasTarget(game, actor, power.rank());
	}

	// R-POWER-08: Queen needs an own card; Jack and Ace need an opponent card; King needs both.
	private static boolean hasTarget(Game game, PlayerState actor, Rank rank) {
		boolean own = hasOccupiedSlot(actor);
		boolean other = game.players().stream().anyMatch(p -> p != actor && hasOccupiedSlot(p));
		return switch (rank) {
			case QUEEN -> own;
			case JACK, ACE -> other;
			default -> own && other;
		};
	}

	private static boolean hasOccupiedSlot(PlayerState player) {
		return player.hand().slots().stream().anyMatch(Slot::isOccupied);
	}

	private static PendingPower requirePower(Game game, Rank expected) {
		PendingPower power = game.pendingPower();
		if (power == null || power.rank() != expected) {
			throw new IllegalCommandException(Reason.WRONG_POWER);
		}
		return power;
	}

	// R-POWER-01, R-POWER-02, R-POWER-04: the target must be another player.
	private static PlayerState opponent(Game game, PlayerState actor, String targetPlayerId) {
		PlayerState target = targetPlayerId == null ? null : game.playerById(targetPlayerId);
		if (target == null || target == actor) {
			throw new IllegalCommandException(Reason.INVALID_TARGET);
		}
		return target;
	}

	private static void view(PlayerState viewer, PlayerState owner, Slot slot, List<GameEvent> events) {
		events.add(new SlotLookedAt(viewer.playerId(), owner.playerId(), slot.index()));
		events.add(new SlotViewed(viewer.playerId(), owner.playerId(), slot.index(), slot.card()));
	}

	private static void swap(Slot a, Slot b) {
		CardInstance fromA = a.card();
		a.place(b.card());
		b.place(fromA);
	}
}
