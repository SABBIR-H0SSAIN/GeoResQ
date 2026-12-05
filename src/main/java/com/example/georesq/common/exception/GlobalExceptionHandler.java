package com.example.georesq.common.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "Resource Not Found", ex.getMessage());
	}

	@ExceptionHandler({ForbiddenActionException.class, AccessDeniedException.class})
	public ProblemDetail handleForbidden(RuntimeException ex) {
		return problem(HttpStatus.FORBIDDEN, "Forbidden", ex.getMessage());
	}

	@ExceptionHandler(AuthenticationException.class)
	public ProblemDetail handleUnauthorized(AuthenticationException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "Unauthorized", "Authentication is required.");
	}

	@ExceptionHandler({ConflictException.class, OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	public ProblemDetail handleConflict(RuntimeException ex) {
		String detail = ex instanceof ConflictException
				? ex.getMessage()
				: "The request conflicts with the current resource state.";
		return problem(HttpStatus.CONFLICT, "Conflict", detail);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
		ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "Validation Failed", "One or more fields are invalid.");
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		detail.setProperty("errors", fieldErrors);
		return detail;
	}

	@ExceptionHandler({ConstraintViolationException.class, IllegalArgumentException.class})
	public ProblemDetail handleBadRequest(RuntimeException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage());
	}

	@ExceptionHandler(ResponseStatusException.class)
	public ProblemDetail handleResponseStatus(ResponseStatusException ex) {
		HttpStatusCode status = ex.getStatusCode();
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, ex.getReason());
		detail.setProperty("timestamp", Instant.now().toString());
		return detail;
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex) {
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "An unexpected error occurred.");
	}

	private ProblemDetail problem(HttpStatus status, String title, String message) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
		detail.setTitle(title);
		detail.setProperty("timestamp", Instant.now().toString());
		return detail;
	}
}
