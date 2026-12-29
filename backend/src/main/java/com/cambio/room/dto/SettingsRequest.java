package com.cambio.room.dto;

import jakarta.validation.constraints.Min;

/**
 * The host's settings. Every field is optional: a missing one keeps its default (when creating) or its
 * current value (when updating). Ranges are checked by the game settings themselves. Seating is one of
 * JOIN_ORDER, RANDOM_START, RANDOM_EACH_ROUND.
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
		Integer undealtPenaltyPoints,
		String seating,
		Integer reconnectSeconds,
		Integer viewSeconds,
		Integer lookSeconds,
		Integer flashSeconds) {

	/** Without viewing times: the room keeps its current ones. */
	public SettingsRequest(Integer rounds, Integer minCircles, Integer peekSeconds, Integer stackSeconds, Integer powerSeconds,
			Integer turnSeconds, Integer wrongCambioPenalty, Integer correctCambioOthersBonus, Integer undealtPenaltyPoints,
			String seating, Integer reconnectSeconds) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, seating, reconnectSeconds, null, null, null);
	}

	/** Without a seating choice: the room keeps its current one (or the default for a new room). */
	public SettingsRequest(Integer rounds, Integer minCircles, Integer peekSeconds, Integer stackSeconds, Integer powerSeconds,
			Integer turnSeconds, Integer wrongCambioPenalty, Integer correctCambioOthersBonus, Integer undealtPenaltyPoints) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, null, null, null, null, null);
	}

	/** Without a time to come back: the room keeps its current one. */
	public SettingsRequest(Integer rounds, Integer minCircles, Integer peekSeconds, Integer stackSeconds, Integer powerSeconds,
			Integer turnSeconds, Integer wrongCambioPenalty, Integer correctCambioOthersBonus, Integer undealtPenaltyPoints,
			String seating) {
		this(rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, wrongCambioPenalty,
				correctCambioOthersBonus, undealtPenaltyPoints, seating, null, null, null, null);
	}
}
