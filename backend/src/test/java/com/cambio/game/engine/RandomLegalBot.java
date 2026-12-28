package com.cambio.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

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
import com.cambio.game.engine.IllegalCommandException.Reason;

/**
 * Plays one random legal action at a time for whoever is up, including deliberate wrong stacks, timeouts,
 * skipped powers and players leaving. A test tool: it reads the whole game state, hidden cards included.
 */
final class RandomLegalBot {

	/** What happened: a plain-words line and the engine events it produced. */
	record Step(String description, List<GameEvent> events) {
	}

	private final GameEngine engine;
	private final SplittableRandom random;

	RandomLegalBot(GameEngine engine, SplittableRandom random) {
		this.engine = engine;
		this.random = random;
	}

	Step next(Game game) {
		int surprise = random.nextInt(800);
		if (surprise == 0 && game.phase() != Phase.GAME_OVER) {
			PlayerState target = randomOf(game.players().stream().filter(p -> !p.hasLeft()).toList());
			return new Step("the host puts " + target.playerId() + " away", engine.putAway(game, target.playerId()));
		}
		if (surprise == 1 && game.phase() != Phase.GAME_OVER) {
			PlayerState target = randomOf(game.players().stream().filter(p -> !p.hasLeft()).toList());
			return new Step(target.playerId() + " is back", engine.playerReturned(game, target.playerId()));
		}
		if (surprise <= 3 && game.phase() != Phase.GAME_OVER) {
			PlayerState leaver = randomOf(game.players().stream().filter(p -> !p.hasLeft()).toList());
			return new Step(leaver.playerId() + " leaves the game for good", engine.playerLeft(game, leaver.playerId()));
		}
		return switch (game.phase()) {
			case PEEK -> new Step("the start-of-round peek ends", engine.endPeek(game));
			case TURN_START -> turnStart(game);
			case AWAITING_PLACEMENT -> placement(game);
			case AWAITING_POWER -> power(game);
			case STACK_WINDOW -> stackWindow(game);
			case ROUND_OVER -> new Step("the next round is dealt", engine.startNextRound(game));
			case GAME_OVER -> throw new IllegalStateException("The game is over");
		};
	}

	private Step turnStart(Game game) {
		String who = game.currentPlayer().playerId();
		int roll = random.nextInt(100);
		if (roll < 3) {
			return new Step(who + " runs out of time", engine.expireTurn(game));
		}
		if (roll >= 92) {
			return new Step(who + " skips the turn", engine.apply(game, new Command.PassTurn(who)));
		}
		int cambioChance = 2 + Math.min(25, game.turnsPlayed() / Math.max(1, (int) game.remainingPlayers()) * 3);
		if (roll < 3 + cambioChance) {
			try {
				return new Step(who + " calls CAMBIO", engine.apply(game, new CallCambio(who)));
			} catch (IllegalCommandException tooEarly) {
				if (tooEarly.reason() != Reason.CAMBIO_TOO_EARLY) {
					throw tooEarly;
				}
			}
		}
		if (canDraw(game) && random.nextInt(100) < 70) {
			List<GameEvent> events = engine.apply(game, new DrawFromDeck(who));
			return new Step(who + " draws " + CardText.of(game.heldCard()) + " from the deck", events);
		}
		CardInstance top = game.discardTop();
		return new Step(who + " takes the " + CardText.of(top) + " from the discard pile", engine.apply(game, new TakeDiscard(who)));
	}

	private Step placement(Game game) {
		PlayerState player = game.currentPlayer();
		String who = player.playerId();
		CardInstance held = game.heldCard();
		if (random.nextInt(100) < 2) {
			return new Step(who + " runs out of time holding the " + CardText.of(held), engine.expireTurn(game));
		}
		List<Slot> occupied = occupied(player);
		boolean mustSwap = game.isHeldFromDiscard();
		if (!occupied.isEmpty() && (mustSwap || random.nextInt(100) < 60)) {
			Slot slot = randomOf(occupied);
			String text = who + " swaps the " + CardText.of(held) + " into slot " + slot.index() + ", putting the " + CardText.of(slot.card()) + " on the discard pile";
			return new Step(text, engine.apply(game, new SwapDrawn(who, slot.index())));
		}
		if (mustSwap) {
			return new Step(who + " has no card to swap and runs out of time", engine.expireTurn(game));
		}
		return new Step(who + " throws the " + CardText.of(held) + " on the discard pile", engine.apply(game, new DiscardDrawn(who)));
	}

	private Step power(Game game) {
		PendingPower power = game.pendingPower();
		PlayerState actor = game.currentPlayer();
		String who = actor.playerId();
		int roll = random.nextInt(100);
		if (roll < 12) {
			return new Step(who + " skips the " + power.rank() + " power", engine.apply(game, new SkipPower(who)));
		}
		if (roll < 15) {
			return new Step(who + " runs out of time for the " + power.rank() + " power", engine.expirePower(game));
		}
		PlayerState target = randomOf(game.players().stream().filter(p -> p != actor && !occupied(p).isEmpty()).toList(), null);
		return switch (power.rank()) {
			case QUEEN -> {
				Slot own = randomOf(occupied(actor));
				yield new Step(who + " uses the Queen: looks at own slot " + own.index() + " (" + CardText.of(own.card()) + ")",
						engine.apply(game, new UseQueen(who, own.index())));
			}
			case JACK -> {
				Slot theirs = randomOf(occupied(target));
				yield new Step(who + " uses the Jack: looks at " + target.playerId() + "'s slot " + theirs.index() + " (" + CardText.of(theirs.card()) + ")",
						engine.apply(game, new UseJack(who, target.playerId(), theirs.index())));
			}
			case ACE -> power.hasViewed() ? aceSwap(game, actor, power) : aceView(game, actor, target);
			default -> {
				Slot own = randomOf(occupied(actor));
				Slot theirs = randomOf(occupied(target));
				yield new Step(who + " uses the King: blind swap of own slot " + own.index() + " with " + target.playerId() + "'s slot " + theirs.index(),
						engine.apply(game, new UseKing(who, own.index(), target.playerId(), theirs.index())));
			}
		};
	}

	private Step aceView(Game game, PlayerState actor, PlayerState target) {
		Slot theirs = randomOf(occupied(target));
		return new Step(actor.playerId() + " uses the Ace: looks at " + target.playerId() + "'s slot " + theirs.index() + " (" + CardText.of(theirs.card()) + ")",
				engine.apply(game, new UseAce(actor.playerId(), target.playerId(), theirs.index())));
	}

	private Step aceSwap(Game game, PlayerState actor, PendingPower power) {
		if (random.nextBoolean()) {
			return new Step(actor.playerId() + " decides not to swap", engine.apply(game, new SkipPower(actor.playerId())));
		}
		Slot own = randomOf(occupied(actor));
		return new Step(actor.playerId() + " swaps own slot " + own.index() + " with " + power.viewedPlayerId() + "'s slot " + power.viewedSlot(),
				engine.apply(game, new AceSwap(actor.playerId(), own.index())));
	}

	/** Mostly lets the window run on; sometimes a player stacks, right or deliberately wrong. */
	private Step stackWindow(Game game) {
		StackWindow window = game.stackWindow();
		// After a Jack the window is only time to look: it can only be closed (D-071).
		if (!window.stackable() || random.nextInt(100) < 45) {
			return new Step("the stack window for " + window.rank() + " closes", engine.closeStackWindow(game, window.id()));
		}
		PlayerState player = randomOf(game.players().stream().filter(p -> !p.hasLeft() && !occupied(p).isEmpty()).toList(), null);
		if (player == null) {
			return new Step("the stack window for " + window.rank() + " closes", engine.closeStackWindow(game, window.id()));
		}
		List<Slot> matching = occupied(player).stream().filter(s -> s.card().card().rank() == window.rank()).toList();
		boolean tryRight = !matching.isEmpty() && random.nextInt(100) < 60;
		Slot slot = tryRight ? randomOf(matching) : randomOf(occupied(player));
		String text = player.playerId() + " tries to stack slot " + slot.index() + " (" + CardText.of(slot.card()) + ") on the " + window.rank();
		return new Step(text, engine.apply(game, new Stack(player.playerId(), slot.index(), window.id())));
	}

	private static boolean canDraw(Game game) {
		return !game.drawPile().isEmpty() || game.discardSize() > 1;
	}

	private static List<Slot> occupied(PlayerState player) {
		List<Slot> slots = new ArrayList<>();
		for (Slot slot : player.hand().slots()) {
			if (slot.isOccupied()) {
				slots.add(slot);
			}
		}
		return slots;
	}

	private <T> T randomOf(List<T> list) {
		return list.get(random.nextInt(list.size()));
	}

	private <T> T randomOf(List<T> list, T none) {
		return list.isEmpty() ? none : list.get(random.nextInt(list.size()));
	}
}
