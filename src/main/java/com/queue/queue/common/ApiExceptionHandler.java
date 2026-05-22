package com.queue.queue.common;

import com.queue.queue.waitlist.exception.DuplicateSignupException;
import com.queue.queue.waitlist.exception.InvalidPaginationException;
import com.queue.queue.waitlist.exception.WaitlistNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(WaitlistNotFoundException.class)
	ResponseEntity<ProblemDetail> handleWaitlistNotFound() {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProblemDetail.forStatus(HttpStatus.NOT_FOUND));
	}

	@ExceptionHandler(DuplicateSignupException.class)
	ResponseEntity<ProblemDetail> handleDuplicateSignup(DuplicateSignupException exception) {
		ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
		problem.setDetail(exception.getMessage());
		return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> handleValidationFailure(MethodArgumentNotValidException exception) {
		ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
		problem.setDetail("Request validation failed.");
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(InvalidPaginationException.class)
	ResponseEntity<ProblemDetail> handleInvalidPagination(InvalidPaginationException exception) {
		ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
		problem.setDetail(exception.getMessage());
		return ResponseEntity.badRequest().body(problem);
	}
}
