package com.queue.queue.waitlist.dto;

import java.time.Instant;

public record SignupResponse(
		String email,
		String tag,
		Instant joinedAt
) {
}
