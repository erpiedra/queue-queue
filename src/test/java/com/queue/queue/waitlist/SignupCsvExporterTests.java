package com.queue.queue.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SignupCsvExporterTests {

	private final SignupCsvExporter exporter = new SignupCsvExporter();

	@Test
	void writesHeaderAndEscapesCsvFields() throws Exception {
		Waitlist waitlist = new Waitlist("launch", "Launch");
		WaitlistSignup signup = new WaitlistSignup(waitlist, "person@example.com", "comma, quote \" and newline\nend");
		signup.prePersist();
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

		exporter.write(Stream.of(signup), outputStream);

		assertThat(outputStream.toString(StandardCharsets.UTF_8))
				.startsWith("email,tag,joinedAt\n")
				.contains("person@example.com,\"comma, quote \"\" and newline\nend\",");
	}

	@Test
	void writesBlankTagForNullTag() throws Exception {
		Waitlist waitlist = new Waitlist("launch", "Launch");
		WaitlistSignup signup = new WaitlistSignup(waitlist, "person@example.com", null);
		signup.prePersist();
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

		exporter.write(Stream.of(signup), outputStream);

		assertThat(outputStream.toString(StandardCharsets.UTF_8))
				.contains("person@example.com,,");
	}
}
