package com.queue.queue.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import com.queue.queue.config.SignupRateLimitProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class InMemorySlidingWindowRateLimiterTests {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-05-21T12:00:00Z"));
	private final InMemorySlidingWindowRateLimiter rateLimiter = new InMemorySlidingWindowRateLimiter(
			new SignupRateLimitProperties(true, Duration.ofSeconds(60), 2),
			clock
	);

	@Test
	void rejectsRequestsOverLimitUntilWindowSlides() {
		assertThat(rateLimiter.check("signup:launch:ip:127.0.0.1").allowed()).isTrue();
		assertThat(rateLimiter.check("signup:launch:ip:127.0.0.1").allowed()).isTrue();

		RateLimitDecision rejected = rateLimiter.check("signup:launch:ip:127.0.0.1");
		assertThat(rejected.allowed()).isFalse();
		assertThat(rejected.remaining()).isZero();
		assertThat(rejected.retryAfter()).isEqualTo(Duration.ofSeconds(60));

		clock.advance(Duration.ofSeconds(61));

		RateLimitDecision allowed = rateLimiter.check("signup:launch:ip:127.0.0.1");
		assertThat(allowed.allowed()).isTrue();
		assertThat(allowed.remaining()).isEqualTo(1);
	}

	@Test
	void usesSeparateBucketsForDifferentKeys() {
		assertThat(rateLimiter.check("signup:launch:ip:127.0.0.1").allowed()).isTrue();
		assertThat(rateLimiter.check("signup:launch:ip:127.0.0.1").allowed()).isTrue();

		assertThat(rateLimiter.check("signup:launch:ip:10.0.0.2").allowed()).isTrue();
	}

	private static final class MutableClock extends Clock {

		private Instant instant;

		private MutableClock(Instant instant) {
			this.instant = instant;
		}

		private void advance(Duration duration) {
			instant = instant.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneId.of("UTC");
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return Clock.fixed(instant, zone);
		}

		@Override
		public Instant instant() {
			return instant;
		}
	}
}
