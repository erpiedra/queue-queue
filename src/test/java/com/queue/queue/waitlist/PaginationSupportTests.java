package com.queue.queue.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.queue.queue.config.PaginationProperties;
import com.queue.queue.waitlist.exception.InvalidPaginationException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class PaginationSupportTests {

	@Test
	void returnsUnpagedWhenNoPageSizeAndNoMaxPageSizeAreConfigured() {
		Pageable pageable = new PaginationSupport(new PaginationProperties(null)).pageRequest(0, null);

		assertThat(pageable.isUnpaged()).isTrue();
	}

	@Test
	void usesConfiguredMaxPageSizeWhenNoPageSizeIsProvided() {
		Pageable pageable = new PaginationSupport(new PaginationProperties(25)).pageRequest(0, null);

		assertThat(pageable.isPaged()).isTrue();
		assertThat(pageable.getPageSize()).isEqualTo(25);
	}

	@Test
	void rejectsSizeAboveConfiguredMaxPageSize() {
		assertThatThrownBy(() -> new PaginationSupport(new PaginationProperties(25)).pageRequest(0, 26))
				.isInstanceOf(InvalidPaginationException.class)
				.hasMessage("Size must be less than or equal to 25.");
	}
}
