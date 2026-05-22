package com.queue.queue.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "queue.rate-limit.signup")
public record SignupRateLimitProperties(
		boolean enabled,
		@NotNull
		Duration window,
		@Min(1)
		int maxRequests
) {
}
