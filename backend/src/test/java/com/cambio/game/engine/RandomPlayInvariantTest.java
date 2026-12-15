package com.cambio.game.engine;

import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cambio.game.engine.Command.DiscardDrawn;
import com.cambio.game.engine.Command.DrawFromDeck;
import com.cambio.game.engine.Command.SwapDrawn;
import com.cambio.game.engine.Command.TakeDiscard;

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
			} else {
				int pick = choice.nextInt(10);
				if (pick == 0) {
					engine.expireTurn(game);
				} else if (pick < 4 && !game.isHeldFromDiscard()) {
					engine.apply(game, new DiscardDrawn(who));
				} else {
					engine.apply(game, new SwapDrawn(who, 1 + choice.nextInt(5)));
				}
			}
			GameInvariants.assertAllFiftyTwoCardsAccounted(game);
		}
	}

	private static boolean canDraw(Game game) {
		return !game.drawPile().isEmpty() || game.discardSize() > 1;
	}
}
