package com.cambio.room.dto;

/** The settings as shown to everyone in the lobby. */
public record SettingsInfo(int rounds, int minCircles, int peekSeconds, int stackSeconds, int powerSeconds, int turnSeconds,
		int wrongCambioPenalty, int correctCambioOthersBonus, int undealtPenaltyPoints, String seating, int reconnectSeconds,
		int viewSeconds, int lookSeconds, int flashSeconds) {
}
