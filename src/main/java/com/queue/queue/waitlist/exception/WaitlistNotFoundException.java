package com.queue.queue.waitlist.exception;

public class WaitlistNotFoundException extends RuntimeException {

	public WaitlistNotFoundException(String publicId) {
		super("Waitlist not found: " + publicId);
	}
}
