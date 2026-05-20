package com.queue.queue.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "queue")
public record ApiTokenProperties(
		@NotBlank
		String apiToken
) {
}
