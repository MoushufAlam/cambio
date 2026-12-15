package com.cambio.game.service;

/** A command was refused and nothing changed. Goes back to the sender only. */
public class CommandRejectedException extends RuntimeException {

	private final String commandId;
	private final String code;

	public CommandRejectedException(String commandId, String code) {
		super(code);
		this.commandId = commandId;
		this.code = code;
	}

	public String commandId() {
		return commandId;
	}

	public String code() {
		return code;
	}
}
