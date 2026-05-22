package com.queue.queue.waitlist;

import com.queue.queue.waitlist.dto.CreateSignupRequest;
import com.queue.queue.waitlist.dto.CreateWaitlistRequest;
import com.queue.queue.waitlist.dto.PagedResponse;
import com.queue.queue.waitlist.dto.SignupResponse;
import com.queue.queue.waitlist.dto.WaitlistResponse;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/waitlists")
public class WaitlistController {

	private final WaitlistService waitlistService;

	public WaitlistController(WaitlistService waitlistService) {
		this.waitlistService = waitlistService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public WaitlistResponse createWaitlist(@Valid @RequestBody CreateWaitlistRequest request) {
		return waitlistService.createWaitlist(request);
	}

	@GetMapping
	public PagedResponse<WaitlistResponse> getWaitlists(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(required = false) Integer size) {
		return waitlistService.getWaitlists(page, size);
	}

	@PostMapping("/{publicId}/signups")
	@ResponseStatus(HttpStatus.CREATED)
	public SignupResponse createSignup(@PathVariable String publicId, @Valid @RequestBody CreateSignupRequest request) {
		return waitlistService.createSignup(publicId, request);
	}

	@GetMapping("/{publicId}/signups")
	public PagedResponse<SignupResponse> getSignups(
			@PathVariable String publicId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(required = false) Integer size) {
		return waitlistService.getSignups(publicId, page, size);
	}

	@GetMapping("/{publicId}/signups/export.csv")
	public ResponseEntity<StreamingResponseBody> exportSignupsCsv(@PathVariable String publicId) {
		waitlistService.requireWaitlist(publicId);
		StreamingResponseBody body = outputStream -> waitlistService.exportSignupsCsv(publicId, outputStream);
		return ResponseEntity.ok()
				.contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
						.filename(publicId + "-signups.csv")
						.build()
						.toString())
				.body(body);
	}

	@DeleteMapping("/{publicId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteWaitlist(@PathVariable String publicId) {
		waitlistService.deleteWaitlist(publicId);
	}
}
