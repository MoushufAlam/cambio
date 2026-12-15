package com.cambio.game.dto;

import java.util.List;

/** One player's seat: who, whether they left or are away, and their slots. */
public record SeatView(String playerId, boolean left, boolean away, List<SlotView> slots) {
}
