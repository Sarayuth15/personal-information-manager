package com.pim.common.response;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Stable pagination format for list endpoints, independent of Spring's
 * {@link Page} serialization. {@code page} is zero-based.
 */
public record PageResponse<T>(
		List<T> content,
		int page,
		int size,
		long totalElements,
		int totalPages,
		boolean first,
		boolean last) {

	public PageResponse {
		content = List.copyOf(content);
	}

	/** Converts a page of entities into a page of DTOs. */
	public static <E, T> PageResponse<T> from(Page<E> page, Function<? super E, ? extends T> mapper) {
		List<T> content = page.getContent().stream().<T>map(mapper).toList();
		return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages(), page.isFirst(), page.isLast());
	}

}
