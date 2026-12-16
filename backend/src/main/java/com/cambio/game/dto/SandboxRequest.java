package com.cambio.game.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dev sandbox: the cards to deal. Cards are written "QUEEN_HEARTS"; null means any card.
 *
 * @param hands      one list of five per player
 * @param discardTop the card that starts the discard pile, or null
 */
public record SandboxRequest(@NotNull @Size(min = 2, max = 8) List<List<String>> hands, String discardTop) {
}
