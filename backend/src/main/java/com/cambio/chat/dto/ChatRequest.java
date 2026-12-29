package com.cambio.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A browser asks to say something: a text or one of the quick emotes, never both. Who is speaking comes
 * from the socket, never from here (R-SEC-03). The size limit only stops huge payloads; the 200 characters
 * of R-CHAT-02 are counted after cleaning.
 */
public record ChatRequest(@NotBlank @Size(max = 64) String commandId, @Size(max = 1000) String text, Emote emote) {

	/** The fixed set of quick emotes (R-CHAT-01). */
	public enum Emote {
		LAUGH, WOW, CRY, ANGRY, CLAP, THINK, FIRE, SHH
	}
}
