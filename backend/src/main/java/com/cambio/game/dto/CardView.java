package com.cambio.game.dto;

/** A card that the receiver is allowed to see right now. It appears only where the rules show a card. */
public record CardView(String rank, String suit) {
}
