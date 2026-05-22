package com.queue.queue.ratelimit;

import com.queue.queue.config.SignupRateLimitProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

@Component
public class InMemorySlidingWindowRateLimiter implements RateLimiter {

	private final ConcurrentMap<String, Deque<Instant>> requestsByKey = new ConcurrentHashMap<>();
	private final AtomicInteger requestsSinceCleanup = new AtomicInteger();
	private final SignupRateLimitProperties properties;
	private final Clock clock;

	public InMemorySlidingWindowRateLimiter(SignupRateLimitProperties properties, Clock clock) {
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public RateLimitDecision check(String key) {
		if (!properties.enabled()) {
			return RateLimitDecision.allowed(properties.maxRequests(), properties.maxRequests());
		}

		Instant now = clock.instant();
		Instant cutoff = now.minus(properties.window());
		cleanupExpiredBuckets(cutoff);
		AtomicReference<RateLimitDecision> decision = new AtomicReference<>();

		requestsByKey.compute(key, (ignored, requests) -> {
			if (requests == null) {
				requests = new ArrayDeque<>();
			}
			removeExpiredRequests(requests, cutoff);

			if (requests.size() >= properties.maxRequests()) {
				decision.set(RateLimitDecision.rejected(properties.maxRequests(), retryAfter(requests, now)));
				return requests;
			}

			requests.addLast(now);
			decision.set(RateLimitDecision.allowed(properties.maxRequests(), properties.maxRequests() - requests.size()));
			return requests;
		});

		return decision.get();
	}

	private void removeExpiredRequests(Deque<Instant> requests, Instant cutoff) {
		while (!requests.isEmpty() && !requests.peekFirst().isAfter(cutoff)) {
			requests.removeFirst();
		}
	}


	// Requests clean their own bucket, but one-off IPs would otherwise leave empty
	// buckets behind forever. Run a full-map sweep occasionally to prune those keys.
	// To make this function work not depending on a user request, cleanup can be triggered
	// periodically changing to this following implementation and removing its call
	// from the check() function
	// @Scheduled(fixedDelayString = "${queue.rate-limit.signup.cleanup-interval:60s}")
	// void cleanupExpiredBuckets() {
	//	   Instant cutoff = clock.instant().minus(properties.window());
	private void cleanupExpiredBuckets(Instant cutoff) {
		if (requestsSinceCleanup.incrementAndGet() < 1_000) {
			return;
		}
		requestsSinceCleanup.set(0);

		requestsByKey.forEach((key, requests) -> requestsByKey.computeIfPresent(key, (ignored, currentRequests) -> {
			if (currentRequests != requests) {
				return currentRequests;
			}
			removeExpiredRequests(requests, cutoff);
			return requests.isEmpty() ? null : requests;
		}));
	}

	private Duration retryAfter(Deque<Instant> requests, Instant now) {
		Instant oldestRequest = requests.peekFirst();
		if (oldestRequest == null) {
			return Duration.ZERO;
		}

		Duration retryAfter = Duration.between(now, oldestRequest.plus(properties.window()));
		return retryAfter.isNegative() ? Duration.ZERO : retryAfter;
	}
}
