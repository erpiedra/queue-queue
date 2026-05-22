package com.queue.queue.waitlist;

import com.queue.queue.config.PaginationProperties;
import com.queue.queue.waitlist.exception.InvalidPaginationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class PaginationSupport {

	private final PaginationProperties properties;

	public PaginationSupport(PaginationProperties properties) {
		this.properties = properties;
	}

	public Pageable pageRequest(int page, Integer size) {
		if (page < 0) {
			throw new InvalidPaginationException("Page must be greater than or equal to 0.");
		}
		if (size == null) {
			return properties.maxPageSize() == null ? Pageable.unpaged() : PageRequest.of(page, properties.maxPageSize());
		}
		if (size < 1) {
			throw new InvalidPaginationException("Size must be greater than or equal to 1.");
		}
		if (properties.maxPageSize() != null && size > properties.maxPageSize()) {
			throw new InvalidPaginationException("Size must be less than or equal to %d.".formatted(properties.maxPageSize()));
		}
		return PageRequest.of(page, size);
	}
}
