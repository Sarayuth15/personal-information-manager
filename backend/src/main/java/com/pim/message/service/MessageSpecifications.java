package com.pim.message.service;

import com.pim.message.entity.TelegramMessage;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the JPA query for message lists. Values are always bound as
 * parameters (never concatenated into SQL), and LIKE wildcards in the search
 * text are escaped so they match literally.
 */
final class MessageSpecifications {

	static final char LIKE_ESCAPE = '\\';

	private MessageSpecifications() {
	}

	static Specification<TelegramMessage> forUser(Long userId, MessageSearchCriteria criteria) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("user").get("id"), userId));
			if (criteria.query() != null) {
				// Case- and accent-insensitive through the column's utf8mb4_0900_ai_ci collation.
				predicates.add(cb.like(root.get("rawText"), "%" + escapeLike(criteria.query()) + "%", LIKE_ESCAPE));
			}
			if (criteria.from() != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("messageDate"), criteria.from()));
			}
			if (criteria.to() != null) {
				predicates.add(cb.lessThan(root.get("messageDate"), criteria.to()));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}

	/** Escapes {@code \ % _} so user input is matched literally in a LIKE pattern. */
	static String escapeLike(String text) {
		StringBuilder escaped = new StringBuilder(text.length());
		for (char c : text.toCharArray()) {
			if (c == LIKE_ESCAPE || c == '%' || c == '_') {
				escaped.append(LIKE_ESCAPE);
			}
			escaped.append(c);
		}
		return escaped.toString();
	}

}
