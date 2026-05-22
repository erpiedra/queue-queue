package com.queue.queue.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.queue.queue.ratelimit.RateLimitDecision;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SignupRateLimitFilterTests {

	@Test
	void returnsTooManyRequestsWhenSignupLimitIsExceeded() throws Exception {
		SignupRateLimitFilter filter = new SignupRateLimitFilter(
				key -> RateLimitDecision.rejected(2, Duration.ofSeconds(42))
		);
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/waitlists/launch/signups");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertThat(response.getStatus()).isEqualTo(429);
		assertThat(response.getHeader("X-RateLimit-Limit")).isEqualTo("2");
		assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
		assertThat(response.getHeader("Retry-After")).isEqualTo("42");
		assertThat(response.getContentAsString()).contains("Signup rate limit exceeded.");
	}

	@Test
	void skipsNonSignupRequests() throws Exception {
		SignupRateLimitFilter filter = new SignupRateLimitFilter(key -> {
			throw new AssertionError("Rate limiter should not be called.");
		});
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/waitlists/launch/signups");
		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain();

		filter.doFilter(request, response, chain);

		assertThat(response.getStatus()).isEqualTo(200);
		assertThat(chain.getRequest()).isSameAs(request);
	}
}
