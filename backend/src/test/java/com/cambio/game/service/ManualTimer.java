package com.cambio.game.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Test helper: timers that fire only when the test says so, even if they were cancelled (a late timer). */
public class ManualTimer extends GameTimer {

	public static final class Entry {
		public final Duration delay;
		private final Runnable task;
		private volatile boolean cancelled;

		private Entry(Duration delay, Runnable task) {
			this.delay = delay;
			this.task = task;
		}

		public void fire() {
			task.run();
		}

		public boolean isCancelled() {
			return cancelled;
		}
	}

	private final List<Entry> entries = new ArrayList<>();

	public ManualTimer() {
		super(null);
	}

	@Override
	public synchronized Runnable after(Duration delay, Runnable task) {
		Entry entry = new Entry(delay, task);
		entries.add(entry);
		return () -> entry.cancelled = true;
	}

	/** The timer that is running now, or null. */
	public synchronized Entry running() {
		List<Entry> live = entries.stream().filter(e -> !e.cancelled).toList();
		return live.isEmpty() ? null : live.get(live.size() - 1);
	}

	/** The newest running timer of exactly this length, or null. Tests with many rooms must say which wait they mean. */
	public synchronized Entry running(Duration delay) {
		List<Entry> live = entries.stream().filter(e -> !e.cancelled && e.delay.equals(delay)).toList();
		return live.isEmpty() ? null : live.get(live.size() - 1);
	}

	public synchronized long liveCount() {
		return entries.stream().filter(e -> !e.cancelled).count();
	}
}
