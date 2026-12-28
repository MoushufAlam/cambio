package com.cambio.game.service;

import com.cambio.common.exception.ValidationFailedException;
import com.cambio.game.dto.CommandRequest;
import com.cambio.game.dto.CommandRequest.Payload;
import com.cambio.game.engine.Command;
import com.cambio.game.engine.IllegalCommandException;
import com.cambio.game.engine.IllegalCommandException.Reason;
import com.cambio.game.engine.PendingPower;

/** Turns a wire command into an engine command. The player id comes from the socket, never from the payload (R-SEC-03). */
final class CommandMapper {

	private static final Payload EMPTY = new Payload(null, null, null, null);

	private CommandMapper() {
	}

	static Command toEngine(String playerId, CommandRequest request, PendingPower waiting) {
		Payload p = request.payload() == null ? EMPTY : request.payload();
		return switch (request.type()) {
			case DRAW_DECK -> new Command.DrawFromDeck(playerId);
			case TAKE_DISCARD -> new Command.TakeDiscard(playerId);
			case DISCARD -> new Command.DiscardDrawn(playerId);
			case CALL_CAMBIO -> new Command.CallCambio(playerId);
			case SKIP_TURN -> new Command.PassTurn(playerId);
			case SKIP_POWER -> new Command.SkipPower(playerId);
			case SWAP -> new Command.SwapDrawn(playerId, need(p.slot(), "slot"));
			case STACK -> new Command.Stack(playerId, need(p.slot(), "slot"), need(p.windowId(), "windowId"));
			case USE_POWER -> power(playerId, p, waiting);
			default -> throw new IllegalArgumentException(request.type() + " is not a turn command");
		};
	}

	private static Command power(String playerId, Payload p, PendingPower waiting) {
		if (waiting == null) {
			throw new IllegalCommandException(Reason.WRONG_PHASE);
		}
		return switch (waiting.rank()) {
			case QUEEN -> new Command.UseQueen(playerId, need(p.slot(), "slot"));
			case JACK -> new Command.UseJack(playerId, need(p.targetPlayerId(), "targetPlayerId"), need(p.targetSlot(), "targetSlot"));
			case ACE -> waiting.hasViewed()
					? new Command.AceSwap(playerId, need(p.slot(), "slot"))
					: new Command.UseAce(playerId, need(p.targetPlayerId(), "targetPlayerId"), need(p.targetSlot(), "targetSlot"));
			default -> new Command.UseKing(playerId, need(p.slot(), "slot"), need(p.targetPlayerId(), "targetPlayerId"),
					need(p.targetSlot(), "targetSlot"));
		};
	}

	private static <T> T need(T value, String field) {
		if (value == null) {
			throw new ValidationFailedException("payload." + field + " is required");
		}
		return value;
	}
}
