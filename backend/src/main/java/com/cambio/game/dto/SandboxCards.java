package com.cambio.game.dto;

import java.util.List;
import java.util.Map;

/**
 * Dev sandbox only: every card in every hand, by player id, so the rules can be checked by eye. This breaks the
 * rule that hidden cards never leave the server (R-SEC-02) on purpose, which is why the endpoint exists only
 * under dev and test and only for sandbox rooms.
 */
public record SandboxCards(Map<String, List<Held>> hands) {

	public record Held(int slot, CardView card) {
	}
}
