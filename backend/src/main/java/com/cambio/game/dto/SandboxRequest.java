package com.cambio.game.dto;

import java.util.List;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dev sandbox: the cards to deal. Cards are written "QUEEN_HEARTS"; null means any card.
 *
 * @param hands      one list of five per player
 * @param discardTop the card that starts the discard pile, or null
 * @param drawPile   the whole draw pile, top first, or null for all remaining cards shuffled
 * @param rounds     how many rounds the game has, or null for 5
 */
public record SandboxRequest(@NotNull @Size(min = 2, max = 8) List<List<String>> hands, String discardTop,
		@Size(max = 52) List<@NotNull String> drawPile, @Min(1) Integer rounds) {
}
