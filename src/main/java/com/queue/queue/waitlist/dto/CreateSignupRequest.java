package com.queue.queue.waitlist.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSignupRequest(
		@NotBlank
		@Email
		@Size(max = 320)
		String email,

		@Size(max = 120)
		String tag
) {

	public CreateSignupRequest {
		if (email != null) {
			email = email.trim();
		}
		if (tag != null) {
			tag = tag.trim();
		}
	}
}
