package com.cambio.common.exception;

/** Settings change only before the game and between rounds (R-ROOM-09). */
public class SettingsLockedException extends CambioException {

	public SettingsLockedException() {
		super(ErrorCode.SETTINGS_LOCKED, "Settings cannot be changed during a round");
	}
}
