package com.queue.queue.waitlist;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WaitlistRepository extends JpaRepository<Waitlist, UUID> {

	boolean existsByPublicId(String publicId);

	Optional<Waitlist> findByPublicId(String publicId);

	Page<Waitlist> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
