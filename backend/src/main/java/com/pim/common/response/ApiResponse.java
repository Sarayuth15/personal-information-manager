package com.pim.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.pim.common.exception.ErrorCode;

import java.time.Instant;
import java.util.List;

/**
 * Envelope used by every API endpoint.
 *
 * <pre>
 * { "success": true,  "data": { ... },  "timestamp": "..." }
 * { "success": false, "error": { "code": "...", "message": "..." }, "timestamp": "..." }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, ApiError error, Instant timestamp) {

	public static <T> ApiResponse<T> success(T data) {
		return new ApiResponse<>(true, data, null, Instant.now());
	}

	public static ApiResponse<Void> failure(ErrorCode code, String message) {
		return failure(code, message, List.of());
	}

	public static ApiResponse<Void> failure(ErrorCode code, String message, List<ApiError.FieldViolation> details) {
		return new ApiResponse<>(false, null, new ApiError(code.name(), message, details), Instant.now());
	}

}
