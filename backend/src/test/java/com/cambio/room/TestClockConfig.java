package com.cambio.room;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.cambio.game.engine.MutableClock;

/** Replaces the real clock in Spring tests with one the test controls. */
@TestConfiguration
public class TestClockConfig {

	@Bean
	@Primary
	MutableClock testClock() {
		return new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
	}
}
