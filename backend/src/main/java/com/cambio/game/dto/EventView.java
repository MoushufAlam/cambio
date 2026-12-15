package com.cambio.game.dto;

import java.util.Map;

/** One thing that happened, for animation and the table log. Text values only; cards appear only where the rules make them public. */
public record EventView(String type, Map<String, String> data) {
}
