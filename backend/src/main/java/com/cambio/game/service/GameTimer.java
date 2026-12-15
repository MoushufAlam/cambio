package com.cambio.game.service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ScheduledFuture;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/** Runs something later without blocking a thread. Tests replace it with one they fire by hand. */
@Component
public class GameTimer {

	private final TaskScheduler scheduler;

	public GameTimer(@Qualifier("gameTaskScheduler") TaskScheduler scheduler) {
		this.scheduler = scheduler;
	}

	/** Returns how to cancel it. Cancelling is only a courtesy: a late timer must check for itself that it still applies. */
	public Runnable after(Duration delay, Runnable task) {
		ScheduledFuture<?> future = scheduler.schedule(task, Instant.now().plus(delay));
		return () -> future.cancel(false);
	}
}
