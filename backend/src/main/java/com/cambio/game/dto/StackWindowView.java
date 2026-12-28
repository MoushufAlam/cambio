package com.cambio.game.dto;

/** The open stack window: its id (to send back with a stack) and the rank that may be stacked. */
public record StackWindowView(long id, String rank, boolean stackable) {
}
