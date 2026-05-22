package com.queue.queue.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "queue.pagination")
public record PaginationProperties(
		@Min(1)
		Integer maxPageSize
) {
}
