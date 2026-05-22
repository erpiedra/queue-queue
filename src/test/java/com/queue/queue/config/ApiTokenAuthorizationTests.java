package com.queue.queue.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ApiTokenAuthorizationTests {

	private final ApiTokenAuthorization authorization = new ApiTokenAuthorization(new ApiTokenProperties("test-token"));

	@Test
	void protectsSignupCsvExportRoute() {
		assertThat(authorization.isProtectedRoute("GET", "/api/waitlists/launch/signups/export.csv")).isTrue();
	}
}
