package com.queue.queue.config;

import com.queue.queue.ratelimit.RateLimitDecision;
import com.queue.queue.ratelimit.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;


public class SignupRateLimitFilter extends OncePerRequestFilter {

	private static final Pattern SIGNUP_PATH = Pattern.compile("^/api/waitlists/([^/]+)/signups$");
	private static final String X_FORWARDED_FOR = "X-Forwarded-For";
	private static final int TOO_MANY_REQUESTS = 429;

	private final RateLimiter rateLimiter;

	public SignupRateLimitFilter(RateLimiter rateLimiter) {
		this.rateLimiter = rateLimiter;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		Matcher signupPath = SIGNUP_PATH.matcher(pathFor(request));
		if (!HttpMethod.POST.matches(request.getMethod()) || !signupPath.matches()) {
			filterChain.doFilter(request, response);
			return;
		}

		RateLimitDecision decision = rateLimiter.check(rateLimitKey(signupPath.group(1), request));
		writeRateLimitHeaders(response, decision);

		if (!decision.allowed()) {
			response.setStatus(TOO_MANY_REQUESTS);
			response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
			response.getWriter().write("""
					{"status":429,"title":"Too Many Requests","detail":"Signup rate limit exceeded."}
					""");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String pathFor(HttpServletRequest request) {
		String contextPath = request.getContextPath();
		String requestUri = request.getRequestURI();
		if (contextPath == null || contextPath.isBlank()) {
			return requestUri;
		}
		return requestUri.substring(contextPath.length());
	}

	private String rateLimitKey(String publicId, HttpServletRequest request) {
		return "signup:%s:ip:%s".formatted(publicId, clientIp(request));
	}

	private String clientIp(HttpServletRequest request) {
		String forwardedFor = request.getHeader(X_FORWARDED_FOR);
		if (forwardedFor != null && !forwardedFor.isBlank()) {
			return forwardedFor.split(",", 2)[0].trim();
		}
		return request.getRemoteAddr();
	}

	private void writeRateLimitHeaders(HttpServletResponse response, RateLimitDecision decision) {
		response.setHeader("X-RateLimit-Limit", Integer.toString(decision.limit()));
		response.setHeader("X-RateLimit-Remaining", Integer.toString(decision.remaining()));
		if (!decision.allowed()) {
			response.setHeader("Retry-After", Long.toString(retryAfterSeconds(decision.retryAfter())));
		}
	}

	private long retryAfterSeconds(Duration retryAfter) {
		return Math.max(1, (retryAfter.toMillis() + 999) / 1000);
	}
}
