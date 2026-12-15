package com.cambio.config;

import org.springframework.web.servlet.HandlerInterceptor;

import com.cambio.common.exception.RateLimitedException;
import com.cambio.common.ratelimit.FixedWindowRateLimiter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** R-SEC-07: limits how often one address may call the API, and how often it may create rooms. */
public class RateLimitInterceptor implements HandlerInterceptor {

	private final FixedWindowRateLimiter allRequests;
	private final FixedWindowRateLimiter roomCreations;

	public RateLimitInterceptor(FixedWindowRateLimiter allRequests, FixedWindowRateLimiter roomCreations) {
		this.allRequests = allRequests;
		this.roomCreations = roomCreations;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String address = request.getRemoteAddr();
		if (!allRequests.tryAcquire(address)) {
			throw new RateLimitedException();
		}
		boolean createsRoom = "POST".equals(request.getMethod()) && "/api/rooms".equals(request.getRequestURI());
		if (createsRoom && !roomCreations.tryAcquire(address)) {
			throw new RateLimitedException();
		}
		return true;
	}
}
