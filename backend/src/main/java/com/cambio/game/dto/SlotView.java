package com.cambio.game.dto;

/** One slot of a hand as seen by anyone: its number and whether a face-down card or nothing is there. No card, by design. */
public record SlotView(int slot, SlotState state) {
}
