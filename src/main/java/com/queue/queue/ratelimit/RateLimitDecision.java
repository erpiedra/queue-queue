package com.queue.queue.ratelimit;

import java.time.Duration;

public record RateLimitDecision(
		boolean allowed,
		int limit,
		int remaining,
		Duration retryAfter
) {

	public static RateLimitDecision allowed(int limit, int remaining) {
		return new RateLimitDecision(true, limit, remaining, Duration.ZERO);
	}

	public static RateLimitDecision rejected(int limit, Duration retryAfter) {
		return new RateLimitDecision(false, limit, 0, retryAfter);
	}
}
