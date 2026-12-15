package com.cambio.config;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.cambio.common.ratelimit.FixedWindowRateLimiter;

/** Registers the API rate limits. The numbers come from application.yml so tests can lower them. */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final RateLimitInterceptor interceptor;

	public WebMvcConfig(Clock clock,
			@Value("${cambio.rate-limit.requests-per-minute:300}") int requestsPerMinute,
			@Value("${cambio.rate-limit.room-creations-per-minute:10}") int roomCreationsPerMinute) {
		this.interceptor = new RateLimitInterceptor(
				new FixedWindowRateLimiter(clock, requestsPerMinute, Duration.ofMinutes(1)),
				new FixedWindowRateLimiter(clock, roomCreationsPerMinute, Duration.ofMinutes(1)));
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(interceptor).addPathPatterns("/api/**");
	}
}
