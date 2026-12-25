package com.pim.common.exception;

import com.pim.common.response.ApiError;
import com.pim.common.response.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Comparator;
import java.util.List;

/**
 * Converts every exception raised while handling a request into an
 * {@link ApiResponse} failure.
 *
 * <p>Responses never include stack traces, exception messages from libraries,
 * or the values a client submitted. Unexpected errors are logged server-side
 * and reported to the client only as {@link ErrorCode#INTERNAL_ERROR}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ApiResponse<Void>> handleApiException(ApiException ex) {
		return respond(ex.getErrorCode(), ex.getMessage());
	}

	/** Invalid {@code @Valid @RequestBody}. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiResponse<Void>> handleBodyValidation(MethodArgumentNotValidException ex) {
		List<ApiError.FieldViolation> details = ex.getBindingResult().getFieldErrors().stream()
				.map(this::toViolation)
				.sorted(Comparator.comparing(ApiError.FieldViolation::field))
				.toList();
		return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed", details);
	}

	/** Invalid constrained {@code @RequestParam} / {@code @PathVariable} values. */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<ApiResponse<Void>> handleParameterValidation(HandlerMethodValidationException ex) {
		List<ApiError.FieldViolation> details = ex.getParameterValidationResults().stream()
				.flatMap(result -> result.getResolvableErrors().stream()
						.map(error -> new ApiError.FieldViolation(
								result.getMethodParameter().getParameterName(),
								error.getDefaultMessage())))
				.sorted(Comparator.comparing(ApiError.FieldViolation::field))
				.toList();
		return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed", details);
	}

	/** Bean Validation failures raised outside Spring MVC binding (e.g. in services). */
	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
		List<ApiError.FieldViolation> details = ex.getConstraintViolations().stream()
				.map(violation -> new ApiError.FieldViolation(lastPathNode(violation.getPropertyPath().toString()),
						violation.getMessage()))
				.sorted(Comparator.comparing(ApiError.FieldViolation::field))
				.toList();
		return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed", details);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException ex) {
		return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed",
				List.of(new ApiError.FieldViolation(ex.getParameterName(), "is required")));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed",
				List.of(new ApiError.FieldViolation(ex.getName(), "has an invalid format")));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException ex) {
		return respond(ErrorCode.MALFORMED_REQUEST, "Request body is missing or malformed");
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		return respond(ErrorCode.METHOD_NOT_ALLOWED, "HTTP method not supported for this endpoint");
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
		return respond(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Content type not supported");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
		return respond(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found");
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
		// Logged with the stack trace for diagnosis; the client only sees a generic message.
		log.error("Unhandled exception while processing request", ex);
		return respond(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred");
	}

	private ApiError.FieldViolation toViolation(FieldError error) {
		return new ApiError.FieldViolation(error.getField(), error.getDefaultMessage());
	}

	private static String lastPathNode(String path) {
		int dot = path.lastIndexOf('.');
		return dot >= 0 ? path.substring(dot + 1) : path;
	}

	private static ResponseEntity<ApiResponse<Void>> respond(ErrorCode code, String message) {
		return respond(code, message, List.of());
	}

	private static ResponseEntity<ApiResponse<Void>> respond(ErrorCode code, String message,
			List<ApiError.FieldViolation> details) {
		return ResponseEntity.status(code.getStatus()).body(ApiResponse.failure(code, message, details));
	}

}
