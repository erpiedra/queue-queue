package com.queue.queue;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
		"queue.api-token=test-token",
		"queue.pagination.max-page-size=100",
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
				.andExpect(jsonPath("$.content[0].email").value("person@example.com"))
				.andExpect(jsonPath("$.content[0].tag").value("twitter"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(100))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));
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
	void paginatesWaitlistsWithFixedNewestFirstOrdering() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"First Paged Waitlist"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Second Paged Waitlist"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/waitlists?page=0&size=1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value("second-paged-waitlist"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(2)))
				.andExpect(jsonPath("$.totalPages").value(greaterThanOrEqualTo(2)))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/waitlists?page=1&size=1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value("first-paged-waitlist"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.first").value(false));
	}

	@Test
	void paginatesSignupsWithFixedOldestFirstOrdering() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Signup Pagination Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/signup-pagination-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"one@example.com"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/signup-pagination-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"two@example.com"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/waitlists/signup-pagination-test/signups?page=0&size=1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].email").value("one@example.com"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/waitlists/signup-pagination-test/signups?page=1&size=1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].email").value("two@example.com"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));
	}

	@Test
	void rejectsInvalidPaginationParams() throws Exception {
		mockMvc.perform(get("/api/waitlists?page=-1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Page must be greater than or equal to 0."));

		mockMvc.perform(get("/api/waitlists?size=0")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Size must be greater than or equal to 1."));

		mockMvc.perform(get("/api/waitlists?size=101")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Size must be less than or equal to 100."));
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

	@Test
	void exportsSignupsCsv() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Csv Export Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/csv-export-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"one@example.com","tag":"first"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/csv-export-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"two@example.com","tag":"second"}
								"""))
				.andExpect(status().isCreated());

		MvcResult result = mockMvc.perform(get("/api/waitlists/csv-export-test/signups/export.csv")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(request().asyncStarted())
				.andReturn();

		MvcResult csvResult = mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andExpect(content().contentType("text/csv;charset=UTF-8"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment; filename=\"csv-export-test-signups.csv\"")))
				.andReturn();

		assertThat(csvResult.getResponse().getContentAsString())
				.startsWith("email,tag,joinedAt\n")
				.contains("one@example.com,first,")
				.contains("two@example.com,second,");
		assertThat(csvResult.getResponse().getContentAsString().indexOf("one@example.com"))
				.isLessThan(csvResult.getResponse().getContentAsString().indexOf("two@example.com"));
	}

	@Test
	void exportsCsvWithEscapedFieldsAndBlankNullTags() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Csv Escaping Test"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/csv-escaping-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"escaped@example.com","tag":"comma, quote \\" and newline\\nend"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/waitlists/csv-escaping-test/signups")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"blank@example.com"}
								"""))
				.andExpect(status().isCreated());

		MvcResult result = mockMvc.perform(get("/api/waitlists/csv-escaping-test/signups/export.csv")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(request().asyncStarted())
				.andReturn();

		String csv = mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertThat(csv)
				.contains("escaped@example.com,\"comma, quote \"\" and newline\nend\",")
				.contains("blank@example.com,,");
	}

	@Test
	void exportsHeaderOnlyCsvWhenWaitlistHasNoSignups() throws Exception {
		mockMvc.perform(post("/api/waitlists")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Empty Csv Export Test"}
								"""))
				.andExpect(status().isCreated());

		MvcResult result = mockMvc.perform(get("/api/waitlists/empty-csv-export-test/signups/export.csv")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(request().asyncStarted())
				.andReturn();

		mockMvc.perform(asyncDispatch(result))
				.andExpect(status().isOk())
				.andExpect(content().string("email,tag,joinedAt\n"));
	}

	@Test
	void returnsNotFoundForSignupCsvExportWithoutValidToken() throws Exception {
		mockMvc.perform(get("/api/waitlists/missing/signups/export.csv"))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/waitlists/missing/signups/export.csv")
						.header(HttpHeaders.AUTHORIZATION, "Bearer wrong-token"))
				.andExpect(status().isNotFound());
	}

	@Test
	void returnsNotFoundForMissingWaitlistSignupCsvExport() throws Exception {
		mockMvc.perform(get("/api/waitlists/missing/signups/export.csv")
						.header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
				.andExpect(status().isNotFound());
	}

}
