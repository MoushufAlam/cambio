package com.cambio.game.engine;

/** A game cannot be created because the players or the settings break a rule. */
public class InvalidGameSetupException extends RuntimeException {

	public InvalidGameSetupException(String message) {
		super(message);
	}
}
