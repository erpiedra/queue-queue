package com.queue.queue.waitlist;

import com.opencsv.CSVWriter;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class SignupCsvExporter {

	public void write(Stream<WaitlistSignup> signups, OutputStream outputStream) throws IOException {
		Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8);
		ICSVWriter csvWriter = new CSVWriterBuilder(writer)
				.withLineEnd(CSVWriter.DEFAULT_LINE_END)
				.build();
		try {
			writeRow(csvWriter, "email", "tag", "joinedAt");
			signups.forEach(signup -> writeSignup(csvWriter, signup));
			csvWriter.flush();
		}
		catch (CsvExportException exception) {
			throw exception.ioException;
		}
	}

	private void writeSignup(ICSVWriter writer, WaitlistSignup signup) {
		try {
			writeRow(writer, signup.getEmail(), signup.getTag(), signup.getJoinedAt().toString());
		}
		catch (IOException exception) {
			throw new CsvExportException(exception);
		}
	}

	private void writeRow(ICSVWriter writer, String... values) throws IOException {
		writer.writeNext(values, false);
	}

	private static class CsvExportException extends RuntimeException {

		private final IOException ioException;

		private CsvExportException(IOException cause) {
			super(cause);
			this.ioException = cause;
		}
	}
}
