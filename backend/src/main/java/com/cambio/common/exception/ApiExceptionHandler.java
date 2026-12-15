package com.cambio.common.exception;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error into a ProblemDetail with a stable "code". No stack trace or internal text ever
 * reaches a client; unexpected errors are logged here with their stack trace.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(CambioException.class)
	ResponseEntity<ProblemDetail> handleNamed(CambioException ex) {
		return problem(statusOf(ex.code()), ex.code(), ex.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		List<String> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(e -> e.getField() + ": " + e.getDefaultMessage()).toList();
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The request is not valid");
		detail.setTitle("Validation failed");
		detail.setProperty("code", ErrorCode.VALIDATION_FAILED.name());
		detail.setProperty("errors", errors);
		return ResponseEntity.badRequest().body(detail);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The request body could not be read");
		detail.setTitle("Bad request");
		detail.setProperty("code", ErrorCode.BAD_REQUEST.name());
		return ResponseEntity.badRequest().body(detail);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "Something went wrong");
	}

	private static ResponseEntity<ProblemDetail> problem(HttpStatus status, ErrorCode code, String message) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
		detail.setTitle(status.getReasonPhrase());
		detail.setProperty("code", code.name());
		return ResponseEntity.status(status).body(detail);
	}

	private static HttpStatus statusOf(ErrorCode code) {
		return switch (code) {
			case VALIDATION_FAILED, BAD_REQUEST, INVALID_SETTINGS -> HttpStatus.BAD_REQUEST;
			case INVALID_TOKEN -> HttpStatus.UNAUTHORIZED;
			case NOT_HOST, NOT_ALLOWED -> HttpStatus.FORBIDDEN;
			case ROOM_NOT_FOUND -> HttpStatus.NOT_FOUND;
			case ROOM_FULL, NAME_TAKEN, GAME_ALREADY_STARTED, ROOM_LOCKED, SETTINGS_LOCKED, NO_GAME, NOT_ENOUGH_PLAYERS -> HttpStatus.CONFLICT;
			case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
			case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
		};
	}
}
