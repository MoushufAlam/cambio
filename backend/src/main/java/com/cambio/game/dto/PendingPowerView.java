package com.cambio.game.dto;

/** A power waiting to be used. For an Ace after viewing, the viewed slot is named but never its card. */
public record PendingPowerView(String rank, String playerId, String viewedPlayerId, int viewedSlot) {
}
