package com.cambio.game.engine;

import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.AceSwap;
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

/** Plays thousands of random legal actions and checks that all 52 cards are accounted for after every one. */
class RandomPlayInvariantTest {

	@Test
	@DisplayName("R-SETUP-01 all 52 cards are accounted for after every action of random play (reshuffles included)")
	void r_setup_01_fiftyTwoCardsAfterEveryAction() {
		for (int players = 2; players <= 8; players++) {
			for (long seed = 1; seed <= 20; seed++) {
				playRandomly(players, seed);
			}
		}
	}

	private static void playRandomly(int playerCount, long seed) {
		SplittableRandom choice = new SplittableRandom(seed * 31 + playerCount);
		GameEngine engine = GameFixture.engine(seed);
		Game game = GameFixture.withPlayers(playerCount, seed);
		engine.endPeek(game);

		for (int step = 0; step < 600; step++) {
			if (game.phase() == Phase.ROUND_OVER || game.phase() == Phase.GAME_OVER) {
				return;
			}
			if (choice.nextInt(200) == 0) {
				PlayerState leaver = game.players().get(choice.nextInt(playerCount));
				if (!leaver.hasLeft()) {
					engine.playerLeft(game, leaver.playerId());
					GameInvariants.assertAllFiftyTwoCardsAccounted(game);
					continue;
				}
			}
			String who = game.currentPlayer().playerId();
			if (game.phase() == Phase.TURN_START) {
				int pick = choice.nextInt(10);
				if (pick == 0) {
					engine.expireTurn(game);
				} else if (pick < 6 && canDraw(game)) {
					engine.apply(game, new DrawFromDeck(who));
				} else {
					engine.apply(game, new TakeDiscard(who));
				}
			} else if (game.phase() == Phase.AWAITING_POWER) {
				playPower(engine, game, choice);
			} else if (game.phase() == Phase.STACK_WINDOW) {
				playStackWindow(engine, game, choice);
			} else {
				int pick = choice.nextInt(10);
				if (pick == 0) {
					engine.expireTurn(game);
				} else if (pick < 4 && !game.isHeldFromDiscard()) {
					engine.apply(game, new DiscardDrawn(who));
				} else {
					engine.apply(game, new SwapDrawn(who, occupiedSlot(game.currentPlayer(), choice)));
				}
			}
			GameInvariants.assertAllFiftyTwoCardsAccounted(game);
		}
	}

	private static int occupiedSlot(PlayerState player, SplittableRandom choice) {
		var occupied = player.hand().slots().stream().filter(Slot::isOccupied).toList();
		return occupied.get(choice.nextInt(occupied.size())).index();
	}

	/** Usually closes the window; sometimes a random player stacks a random slot, right or wrong. */
	private static void playStackWindow(GameEngine engine, Game game, SplittableRandom choice) {
		if (choice.nextInt(3) > 0) {
			engine.closeStackWindow(game, game.stackWindow().id());
			return;
		}
		PlayerState player = game.players().get(choice.nextInt(game.players().size()));
		int slot = 1 + choice.nextInt(player.hand().slots().size());
		String before = GameInvariants.snapshot(game);
		try {
			engine.apply(game, new Stack(player.playerId(), slot, game.stackWindow().id()));
		} catch (IllegalCommandException refused) {
			org.assertj.core.api.Assertions.assertThat(GameInvariants.snapshot(game)).isEqualTo(before);
		}
	}

	/** Tries a random power command; a refused one must leave the game exactly as it was, then the power is skipped. */
	private static void playPower(GameEngine engine, Game game, SplittableRandom choice) {
		String who = game.currentPlayer().playerId();
		String other = game.players().get(choice.nextInt(game.players().size())).playerId();
		int slot = 1 + choice.nextInt(6);
		Command command = switch (game.pendingPower().rank()) {
			case QUEEN -> new UseQueen(who, slot);
			case JACK -> new UseJack(who, other, slot);
			case ACE -> game.pendingPower().hasViewed() ? new AceSwap(who, slot) : new UseAce(who, other, slot);
			default -> new UseKing(who, slot, other, 1 + choice.nextInt(6));
		};
		if (choice.nextInt(4) == 0) {
			engine.apply(game, new SkipPower(who));
			return;
		}
		String before = GameInvariants.snapshot(game);
		try {
			engine.apply(game, command);
		} catch (IllegalCommandException refused) {
			org.assertj.core.api.Assertions.assertThat(GameInvariants.snapshot(game)).isEqualTo(before);
			engine.apply(game, new SkipPower(who));
		}
	}

	private static boolean canDraw(Game game) {
		return !game.drawPile().isEmpty() || game.discardSize() > 1;
	}
}
