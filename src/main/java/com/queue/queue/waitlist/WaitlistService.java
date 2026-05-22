package com.queue.queue.waitlist;

import com.queue.queue.waitlist.dto.CreateSignupRequest;
import com.queue.queue.waitlist.dto.CreateWaitlistRequest;
import com.queue.queue.waitlist.dto.PagedResponse;
import com.queue.queue.waitlist.dto.SignupResponse;
import com.queue.queue.waitlist.dto.WaitlistResponse;
import com.queue.queue.waitlist.exception.DuplicateSignupException;
import com.queue.queue.waitlist.exception.WaitlistNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitlistService {

	private static final String RANDOM_SUFFIX_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
	private static final int RANDOM_SUFFIX_LENGTH = 6;

	private final WaitlistRepository waitlistRepository;
	private final WaitlistSignupRepository signupRepository;
	private final SignupCsvExporter signupCsvExporter;
	private final PaginationSupport paginationSupport;
	private final SecureRandom secureRandom = new SecureRandom();

	public WaitlistService(WaitlistRepository waitlistRepository, WaitlistSignupRepository signupRepository,
			SignupCsvExporter signupCsvExporter, PaginationSupport paginationSupport) {
		this.waitlistRepository = waitlistRepository;
		this.signupRepository = signupRepository;
		this.signupCsvExporter = signupCsvExporter;
		this.paginationSupport = paginationSupport;
	}

	@Transactional
	public WaitlistResponse createWaitlist(CreateWaitlistRequest request) {
		String publicId = uniquePublicIdFor(request.name());
		Waitlist waitlist = waitlistRepository.save(new Waitlist(publicId, request.name().trim()));
		return toResponse(waitlist);
	}

	@Transactional(readOnly = true)
	public PagedResponse<WaitlistResponse> getWaitlists(int page, Integer size) {
		return PagedResponse.from(waitlistRepository.findAllByOrderByCreatedAtDesc(pageRequest(page, size))
				.map(this::toResponse));
	}

	@Transactional
	public SignupResponse createSignup(String publicId, CreateSignupRequest request) {
		Waitlist waitlist = waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
		String email = normalizeEmail(request.email());
		if (signupRepository.existsByWaitlistAndEmail(waitlist, email)) {
			throw new DuplicateSignupException("Email is already signed up for this waitlist.");
		}
		try {
			WaitlistSignup signup = signupRepository.save(new WaitlistSignup(waitlist, email, normalizeTag(request.tag())));
			return toResponse(signup);
		}
		catch (DataIntegrityViolationException exception) {
			throw new DuplicateSignupException("Email is already signed up for this waitlist.");
		}
	}

	@Transactional(readOnly = true)
	public PagedResponse<SignupResponse> getSignups(String publicId, int page, Integer size) {
		Waitlist waitlist = waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
		return PagedResponse.from(signupRepository.findAllByWaitlistOrderByJoinedAtAsc(waitlist, pageRequest(page, size))
				.map(this::toResponse));
	}

	@Transactional(readOnly = true)
	public void requireWaitlist(String publicId) {
		waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
	}

	@Transactional(readOnly = true)
	public void exportSignupsCsv(String publicId, OutputStream outputStream) throws IOException {
		Waitlist waitlist = waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
		try (Stream<WaitlistSignup> signups = signupRepository.streamAllByWaitlistOrderByJoinedAtAsc(waitlist)) {
			signupCsvExporter.write(signups, outputStream);
		}
	}

	@Transactional
	public void deleteWaitlist(String publicId) {
		Waitlist waitlist = waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
		waitlistRepository.delete(waitlist);
	}

	private String uniquePublicIdFor(String name) {
		String base = slugify(name);
		if (!waitlistRepository.existsByPublicId(base)) {
			return base;
		}

		String candidate;
		do {
			candidate = base + "-" + randomSuffix();
		}
		while (waitlistRepository.existsByPublicId(candidate));
		return candidate;
	}

	private Pageable pageRequest(int page, Integer size) {
		return paginationSupport.pageRequest(page, size);
	}

	private String slugify(String value) {
		String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-+|-+$)", "");
		return normalized.isBlank() ? "waitlist" : normalized;
	}

	private String randomSuffix() {
		StringBuilder suffix = new StringBuilder(RANDOM_SUFFIX_LENGTH);
		for (int index = 0; index < RANDOM_SUFFIX_LENGTH; index++) {
			suffix.append(RANDOM_SUFFIX_ALPHABET.charAt(secureRandom.nextInt(RANDOM_SUFFIX_ALPHABET.length())));
		}
		return suffix.toString();
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String normalizeTag(String tag) {
		if (tag == null || tag.isBlank()) {
			return null;
		}
		return tag.trim();
	}

	private WaitlistResponse toResponse(Waitlist waitlist) {
		return new WaitlistResponse(waitlist.getPublicId(), waitlist.getName(), waitlist.getCreatedAt(), waitlist.getUpdatedAt());
	}

	private SignupResponse toResponse(WaitlistSignup signup) {
		return new SignupResponse(signup.getEmail(), signup.getTag(), signup.getJoinedAt());
	}
}
