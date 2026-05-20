package com.queue.queue.waitlist;

import com.queue.queue.waitlist.dto.CreateSignupRequest;
import com.queue.queue.waitlist.dto.CreateWaitlistRequest;
import com.queue.queue.waitlist.dto.SignupResponse;
import com.queue.queue.waitlist.dto.WaitlistResponse;
import com.queue.queue.waitlist.exception.DuplicateSignupException;
import com.queue.queue.waitlist.exception.WaitlistNotFoundException;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitlistService {

	private static final String RANDOM_SUFFIX_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
	private static final int RANDOM_SUFFIX_LENGTH = 6;

	private final WaitlistRepository waitlistRepository;
	private final WaitlistSignupRepository signupRepository;
	private final SecureRandom secureRandom = new SecureRandom();

	public WaitlistService(WaitlistRepository waitlistRepository, WaitlistSignupRepository signupRepository) {
		this.waitlistRepository = waitlistRepository;
		this.signupRepository = signupRepository;
	}

	@Transactional
	public WaitlistResponse createWaitlist(CreateWaitlistRequest request) {
		String publicId = uniquePublicIdFor(request.name());
		Waitlist waitlist = waitlistRepository.save(new Waitlist(publicId, request.name().trim()));
		return toResponse(waitlist);
	}

	@Transactional(readOnly = true)
	public List<WaitlistResponse> getWaitlists() {
		return waitlistRepository.findAllByOrderByCreatedAtDesc()
				.stream()
				.map(this::toResponse)
				.toList();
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
	public List<SignupResponse> getSignups(String publicId) {
		Waitlist waitlist = waitlistRepository.findByPublicId(publicId)
				.orElseThrow(() -> new WaitlistNotFoundException(publicId));
		return signupRepository.findAllByWaitlistOrderByJoinedAtAsc(waitlist)
				.stream()
				.map(this::toResponse)
				.toList();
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
