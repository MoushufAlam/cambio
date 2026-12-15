package com.cambio.common.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Allows at most {@code limit} actions per key in each fixed time window (R-SEC-07). The clock is
 * injected so tests can move time. Old keys are dropped as new windows begin.
 */
public final class FixedWindowRateLimiter {

	private record Window(Instant start, int count) {
	}

	private final Clock clock;
	private final int limit;
	private final Duration length;
	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	public FixedWindowRateLimiter(Clock clock, int limit, Duration length) {
		this.clock = clock;
		this.limit = limit;
		this.length = length;
	}

	/** True if this action is allowed; false if the key is over its limit for the current window. */
	public boolean tryAcquire(String key) {
		Instant now = clock.instant();
		boolean[] allowed = {false};
		windows.compute(key, (k, window) -> {
			if (window == null || !now.isBefore(window.start().plus(length))) {
				allowed[0] = true;
				return new Window(now, 1);
			}
			if (window.count() < limit) {
				allowed[0] = true;
				return new Window(window.start(), window.count() + 1);
			}
			return window;
		});
		if (windows.size() > 10_000) {
			windows.values().removeIf(w -> !now.isBefore(w.start().plus(length)));
		}
		return allowed[0];
	}
}
