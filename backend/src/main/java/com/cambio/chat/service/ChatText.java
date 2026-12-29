package com.cambio.chat.service;

/** What a message may contain: plain characters on one line. */
final class ChatText {

	/** R-CHAT-02, counted as a person counts them: an emoji is one. */
	static final int MAX_CHARACTERS = 200;

	private ChatText() {
	}

	/**
	 * Line breaks and tabs become spaces; other control characters and the marks that turn text right to
	 * left (used to disguise what was written) are removed. The result is trimmed.
	 */
	static String clean(String raw) {
		StringBuilder kept = new StringBuilder();
		raw.codePoints().forEach(c -> {
			if (Character.isWhitespace(c)) {
				kept.append(' ');
			} else if (!Character.isISOControl(c) && !isDirectionMark(c)) {
				kept.appendCodePoint(c);
			}
		});
		return kept.toString().strip();
	}

	static boolean fits(String cleaned) {
		return !cleaned.isEmpty() && cleaned.codePointCount(0, cleaned.length()) <= MAX_CHARACTERS;
	}

	private static boolean isDirectionMark(int c) {
		return c == 0x200E || c == 0x200F || (c >= 0x202A && c <= 0x202E) || (c >= 0x2066 && c <= 0x2069);
	}
}
