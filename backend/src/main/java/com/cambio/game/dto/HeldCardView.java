package com.cambio.game.dto;

/** The card the receiver took this turn and has not placed yet. Only the holder ever gets this. */
public record HeldCardView(CardView card, boolean fromDiscard) {
}
