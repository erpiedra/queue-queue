package com.queue.queue.waitlist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWaitlistRequest(
		@NotBlank
		@Size(max = 200)
		String name
) {

	public CreateWaitlistRequest {
		if (name != null) {
			name = name.trim();
		}
	}
}
