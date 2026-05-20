package com.queue.queue.waitlist.dto;

import java.time.Instant;

public record WaitlistResponse(
		String id,
		String name,
		Instant createdAt,
		Instant updatedAt
) {
}
