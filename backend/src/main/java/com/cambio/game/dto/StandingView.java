package com.cambio.game.dto;

/** One line of the final ranking. */
public record StandingView(String playerId, int cumulativeScore, int rank, boolean left, boolean winner) {
}
