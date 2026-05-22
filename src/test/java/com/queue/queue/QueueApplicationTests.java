package com.queue.queue;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
		"queue.api-token=test-token",
		"queue.rate-limit.signup.window=60s",
		"queue.rate-limit.signup.max-requests=2"
})
class QueueApplicationTests {

	@Container
	@ServiceConnection
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	MockMvc mockMvc;

	@Test
	void createsWaitlistAndAcceptsSignup() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"My Product Launch"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("my-product-launch"))
				.andExpect(jsonPath("$.name").value("My Product Launch"));

		mockMvc.perform(post("/api/waitlists/my-product-launch/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":" Person@Example.com ","tag":"twitter"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("person@example.com"))
				.andExpect(jsonPath("$.tag").value("twitter"));

		mockMvc.perform(get("/api/waitlists/my-product-launch/signups")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].email").value("person@example.com"))
				.andExpect(jsonPath("$[0].tag").value("twitter"));
	}

	@Test
	void returnsNotFoundForMissingOrWrongToken() throws Exception {
		mockMvc.perform(get("/api/waitlists"))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer wrong-token"))
				.andExpect(status().isNotFound());
	}

	@Test
	void createsUniquePublicIdWhenNameIsAlreadyTaken() throws Exception {
		String body = """
				{"name":"Launch List"}
				""";

		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("launch-list"));

		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id", matchesPattern("launch-list-[a-z0-9]{6}")));
	}

	@Test
	void rejectsDuplicateSignupForSameWaitlist() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Duplicate Test"}
								"""))
				.andExpect(status().isCreated());

		String body = """
				{"email":"person@example.com"}
				""";

		mockMvc.perform(post("/api/waitlists/duplicate-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/duplicate-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isConflict());
	}

	@Test
	void deletesWaitlistAndItsSignups() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Delete Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/delete-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"person@example.com"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/api/waitlists/delete-test")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/waitlists/delete-test/signups")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isNotFound());
	}

	@Test
	void rateLimitsPublicSignupCreationByWaitlistAndClientIp() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Rate Limit Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/rate-limit-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"one@example.com"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("one@example.com"));

		mockMvc.perform(post("/api/waitlists/rate-limit-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"two@example.com"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("two@example.com"));

		mockMvc.perform(post("/api/waitlists/rate-limit-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"three@example.com"}
								"""))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(jsonPath("$.detail").value("Signup rate limit exceeded."));
	}

	@Test
	void rateLimitBucketsAreSeparateForDifferentForwardedIps() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Forwarded Ip Limit Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/forwarded-ip-limit-test/signups")
						.header("X-Forwarded-For", "203.0.113.10")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"one@example.com"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/forwarded-ip-limit-test/signups")
						.header("X-Forwarded-For", "203.0.113.10")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"two@example.com"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/forwarded-ip-limit-test/signups")
						.header("X-Forwarded-For", "203.0.113.11")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"three@example.com"}
								"""))
				.andExpect(status().isCreated());
	}

}
