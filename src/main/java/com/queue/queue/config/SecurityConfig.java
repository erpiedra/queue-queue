package com.queue.queue.config;

import com.queue.queue.ratelimit.RateLimiter;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableConfigurationProperties({ ApiTokenProperties.class, PaginationProperties.class, SignupRateLimitProperties.class })
public class SecurityConfig {

	@Bean
	ApiTokenAuthorization apiTokenAuthorization(ApiTokenProperties properties) {
		return new ApiTokenAuthorization(properties);
	}

	@Bean
	ApiTokenAuthenticationFilter apiTokenAuthenticationFilter(ApiTokenAuthorization authorization) {
		return new ApiTokenAuthenticationFilter(authorization);
	}

	@Bean
	SignupRateLimitFilter signupRateLimitFilter(RateLimiter rateLimiter) {
		return new SignupRateLimitFilter(rateLimiter);
	}

	@Bean
	FilterRegistrationBean<ApiTokenAuthenticationFilter> apiTokenFilterRegistration(ApiTokenAuthenticationFilter filter) {
		FilterRegistrationBean<ApiTokenAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setUrlPatterns(List.of("/api/waitlists", "/api/waitlists/*"));
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
		return registration;
	}

	@Bean
	FilterRegistrationBean<SignupRateLimitFilter> signupRateLimitFilterRegistration(SignupRateLimitFilter filter) {
		FilterRegistrationBean<SignupRateLimitFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setUrlPatterns(List.of("/api/waitlists/*"));
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
		return registration;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> {
				})
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
				.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOriginPatterns(List.of("*"));
		configuration.setAllowedMethods(List.of("GET", "POST", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}
}
