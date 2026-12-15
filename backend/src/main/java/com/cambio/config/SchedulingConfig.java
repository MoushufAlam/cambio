package com.cambio.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled jobs (room cleanup). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
