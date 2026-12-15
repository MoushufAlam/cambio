package com.cambio.game.engine;

/**
 * One line of the final ranking (R-SCORE-05). Equal scores share a rank, and every player on rank 1 wins.
 * A player who left is listed last, marked left, and cannot win (R-ROOM-08).
 *
 * @param rank 1 for the winners; 0 for a player who left
 */
public record Standing(String playerId, int cumulativeScore, int rank, boolean left, boolean winner) {
}
