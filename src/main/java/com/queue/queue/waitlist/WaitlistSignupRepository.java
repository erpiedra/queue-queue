package com.queue.queue.waitlist;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WaitlistSignupRepository extends JpaRepository<WaitlistSignup, UUID> {

	boolean existsByWaitlistAndEmail(Waitlist waitlist, String email);

	List<WaitlistSignup> findAllByWaitlistOrderByJoinedAtAsc(Waitlist waitlist);
}
