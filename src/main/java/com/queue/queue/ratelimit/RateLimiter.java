package com.queue.queue.ratelimit;

public interface RateLimiter {

	RateLimitDecision check(String key);
}
