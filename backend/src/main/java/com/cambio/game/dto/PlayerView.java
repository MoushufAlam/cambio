package com.cambio.game.dto;

import java.util.List;

/**
 * Everything one player is told about the game at one moment (R-SEC-01, R-SEC-02). Seats show slots as
 * face-down or empty only. The only cards in here are public ones (discard top, round result) and
 * the viewer's own: {@code reveals} (time limited) and {@code heldCard}.
 *
 * @param version       grows with every change; clients ignore older views (D-021)
 * @param reveals       cards this viewer, or everyone, may see until their expiry
 * @param lastRound     set only while the round or game is over
 * @param standings     set only when the game is over
 * @param allowedActions the command types this viewer may send right now; the page only mirrors it, the server still decides (H3)
 */
public record PlayerView(long version, String viewerId, String phase, int round, String currentPlayerId,
		int drawPileSize, int discardSize, CardView discardTop, List<SeatView> seats, List<ScoreView> scores,
		StackWindowView stackWindow, PendingPowerView pendingPower, HeldCardView heldCard, List<RevealView> reveals,
		RoundResultView lastRound, List<StandingView> standings, List<String> allowedActions) {
}
