package com.pim.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Error part of an {@link ApiResponse}.
 *
 * @param code    machine-readable code from {@link com.pim.common.exception.ErrorCode}
 * @param message human-readable summary, safe to show to users
 * @param details per-field problems, present only for validation errors
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(String code, String message, List<FieldViolation> details) {

	public ApiError {
		details = details == null ? List.of() : List.copyOf(details);
	}

	/** A single invalid field. The rejected value is deliberately not included. */
	public record FieldViolation(String field, String message) {
	}

}
