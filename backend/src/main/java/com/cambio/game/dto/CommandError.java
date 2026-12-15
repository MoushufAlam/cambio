package com.cambio.game.dto;

/** Sent only to the player whose command was refused. The code is stable and says nothing about hidden cards. */
public record CommandError(String commandId, String code) {
}
