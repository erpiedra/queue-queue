package com.queue.queue.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

public class ApiTokenAuthenticationFilter extends OncePerRequestFilter {

	private final ApiTokenAuthorization authorization;

	public ApiTokenAuthenticationFilter(ApiTokenAuthorization authorization) {
		this.authorization = authorization;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (authorization.isProtectedRoute(request.getMethod(), authorization.pathFor(request))
				&& !authorization.hasValidToken(request)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		filterChain.doFilter(request, response);
	}
}
