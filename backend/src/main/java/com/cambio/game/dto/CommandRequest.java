package com.cambio.game.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Something a player's browser asks for. Who is asking comes from their socket, never from here (R-SEC-03).
 *
 * @param commandId chosen by the client; the same id is carried out only once
 * @param payload   only the fields the command needs, see {@link Type}
 */
public record CommandRequest(@NotBlank @Size(max = 64) String commandId, @NotNull Type type, Payload payload) {

	public enum Type {
		/** Host only. */
		START_GAME, NEXT_ROUND,
		DRAW_DECK, TAKE_DISCARD, DISCARD, CALL_CAMBIO, SKIP_POWER,
		/** slot: your own slot. */
		SWAP,
		/** Queen: slot. Jack and Ace: targetPlayerId, targetSlot. Ace swap: slot. King: slot, targetPlayerId, targetSlot. */
		USE_POWER,
		/** slot, windowId. */
		STACK,
		/** The browser tab was hidden or lost focus (R-PEEK-04). */
		SCREEN_LEFT,
		/** "I'm back" after being away (R-TURN-09). */
		I_AM_BACK,
		/** Host only: targetPlayerId (R-ROOM-09). */
		HOST_TIMEOUT, HOST_REMOVE,
		/** Host only: targetPlayerId. Gives a disconnected player another minute to come back (R-ROOM-04). */
		HOST_GIVE_TIME,
		/** "I need a break": the player is put away at once, with no penalty (R-TURN-09). */
		STEP_AWAY,
		/** Skip my turn; with a card taken from the discard pile, put it back and skip (R-TURN-10). */
		SKIP_TURN
	}

	public record Payload(Integer slot, String targetPlayerId, Integer targetSlot, Long windowId) {
	}
}
