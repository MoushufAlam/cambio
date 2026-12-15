package com.cambio.room.dto;

import jakarta.validation.constraints.Min;

/**
 * The host's settings. Every field is optional: a missing one keeps its default (when creating) or its
 * current value (when updating). Ranges are checked by the game settings themselves.
 */
public record SettingsRequest(
		@Min(value = 1, message = "must be at least 1") Integer rounds,
		Integer minCircles,
		Integer peekSeconds,
		Integer stackSeconds,
		Integer powerSeconds,
		Integer turnSeconds,
		Integer wrongCambioPenalty,
		Integer correctCambioOthersBonus,
		Integer undealtPenaltyPoints) {
}
