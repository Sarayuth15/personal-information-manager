package com.pim.message.service;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;

import java.time.Instant;

/**
 * Filters for listing a user's messages. All filters are optional.
 *
 * @param query text to search for (case- and accent-insensitive substring)
 * @param from  include messages sent at or after this time
 * @param to    include messages sent before this time (exclusive)
 */
public record MessageSearchCriteria(String query, Instant from, Instant to) {

	/** Range of MySQL's DATETIME; values outside it make the query fail. */
	private static final Instant EARLIEST = Instant.parse("1000-01-01T00:00:00Z");

	private static final Instant LATEST = Instant.parse("9999-12-31T23:59:59Z");

	public MessageSearchCriteria {
		query = query == null || query.isBlank() ? null : query.trim();
		if (from != null && to != null && !from.isBefore(to)) {
			throw new ApiException(ErrorCode.VALIDATION_FAILED, "'from' must be before 'to'");
		}
		from = clamp(from);
		to = clamp(to);
	}

	private static Instant clamp(Instant value) {
		if (value == null) {
			return null;
		}
		return value.isBefore(EARLIEST) ? EARLIEST : value.isAfter(LATEST) ? LATEST : value;
	}

}
