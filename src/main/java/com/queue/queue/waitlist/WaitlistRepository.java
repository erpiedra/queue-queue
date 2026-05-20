package com.queue.queue.waitlist;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WaitlistRepository extends JpaRepository<Waitlist, UUID> {

	boolean existsByPublicId(String publicId);

	Optional<Waitlist> findByPublicId(String publicId);

	List<Waitlist> findAllByOrderByCreatedAtDesc();
}
