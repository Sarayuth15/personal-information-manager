package com.pim.message.service;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import org.springframework.data.domain.Sort;

import java.util.Locale;

/**
 * Allowed sort orders for message lists. A fixed list (rather than arbitrary
 * {@code sort=property} parameters) keeps sorting on indexed columns only.
 */
public enum MessageSort {

	NEWEST(Sort.by(Sort.Order.desc("messageDate"), Sort.Order.desc("id"))),
	OLDEST(Sort.by(Sort.Order.asc("messageDate"), Sort.Order.asc("id")));

	private final Sort sort;

	MessageSort(Sort sort) {
		this.sort = sort;
	}

	public Sort toSort() {
		return sort;
	}

	/** Parses {@code newest} / {@code oldest}, ignoring case. */
	public static MessageSort parse(String value) {
		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException | NullPointerException ex) {
			throw new ApiException(ErrorCode.VALIDATION_FAILED, "sort must be 'newest' or 'oldest'");
		}
	}

}
