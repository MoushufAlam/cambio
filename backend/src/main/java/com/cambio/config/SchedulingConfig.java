package com.cambio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** Turns on @Scheduled jobs (room cleanup) and provides the threads for game timers. */
@Configuration
@EnableScheduling
public class SchedulingConfig {

	/** Not a default candidate, so it is used only where asked for by name. */
	@Bean(defaultCandidate = false)
	ThreadPoolTaskScheduler gameTaskScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(4);
		scheduler.setThreadNamePrefix("game-timer-");
		scheduler.setRemoveOnCancelPolicy(true);
		return scheduler;
	}
}
