package com.cambio.game.dto;

/** A player's cumulative score (R-SCORE-06). */
public record ScoreView(String playerId, int cumulativeScore) {
}
