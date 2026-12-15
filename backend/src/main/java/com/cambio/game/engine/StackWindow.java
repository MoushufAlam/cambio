package com.cambio.game.engine;

/**
 * The short time after a normal throw in which players may stack (R-STACK-01). The service owns the
 * clock; the id lets it and the players refer to exactly this window (R-STACK-07).
 *
 * @param id   counts up through the game, never reused
 * @param rank the rank of the card that opened the window (R-STACK-02)
 */
public record StackWindow(long id, Rank rank) {
}
