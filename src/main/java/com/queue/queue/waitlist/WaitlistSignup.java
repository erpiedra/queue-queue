package com.queue.queue.waitlist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "waitlist_signups")
public class WaitlistSignup {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "waitlist_id", nullable = false)
	private Waitlist waitlist;

	@Column(nullable = false, columnDefinition = "text")
	private String email;

	@Column(columnDefinition = "text")
	private String tag;

	@Column(name = "joined_at", nullable = false)
	private Instant joinedAt;

	protected WaitlistSignup() {
	}

	public WaitlistSignup(Waitlist waitlist, String email, String tag) {
		this.waitlist = waitlist;
		this.email = email;
		this.tag = tag;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (joinedAt == null) {
			joinedAt = Instant.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public Waitlist getWaitlist() {
		return waitlist;
	}

	public String getEmail() {
		return email;
	}

	public String getTag() {
		return tag;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
