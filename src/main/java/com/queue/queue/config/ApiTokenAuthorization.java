package com.queue.queue.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

public class ApiTokenAuthorization {

	private static final String BEARER_PREFIX = "Bearer ";

	private final byte[] expectedToken;

	public ApiTokenAuthorization(ApiTokenProperties properties) {
		this.expectedToken = properties.apiToken().getBytes(StandardCharsets.UTF_8);
	}

	public boolean isProtectedRoute(String method, String path) {
		if (HttpMethod.POST.matches(method) && "/api/waitlists".equals(path)) {
			return true;
		}
		if (HttpMethod.GET.matches(method) && "/api/waitlists".equals(path)) {
			return true;
		}
		if (HttpMethod.DELETE.matches(method) && path.matches("^/api/waitlists/[^/]+$")) {
			return true;
		}
		if (HttpMethod.GET.matches(method) && path.matches("^/api/waitlists/[^/]+/signups/export\\.csv$")) {
			return true;
		}
		return HttpMethod.GET.matches(method) && path.matches("^/api/waitlists/[^/]+/signups$");
	}

	public boolean hasValidToken(String authorization) {
		if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
			return false;
		}

		byte[] actualToken = authorization.substring(BEARER_PREFIX.length()).getBytes(StandardCharsets.UTF_8);
		return MessageDigest.isEqual(expectedToken, actualToken);
	}

	public boolean hasValidToken(jakarta.servlet.http.HttpServletRequest request) {
		return hasValidToken(request.getHeader(HttpHeaders.AUTHORIZATION));
	}

	public String pathFor(jakarta.servlet.http.HttpServletRequest request) {
		String requestUri = request.getRequestURI();
		String contextPath = request.getContextPath();
		if (contextPath != null && !contextPath.isBlank() && requestUri.startsWith(contextPath)) {
			return requestUri.substring(contextPath.length());
		}
		return requestUri;
	}
}
