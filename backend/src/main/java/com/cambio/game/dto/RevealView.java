package com.cambio.game.dto;

/**
 * A card the receiver may see for a short time (peek, power view, wrong-stack flash). The client must
 * delete it at {@code expiresAtEpochMs} (CLAUDE.md section 5); the server stops sending it after that.
 */
public record RevealView(String ownerId, int slot, CardView card, long expiresAtEpochMs) {
}
