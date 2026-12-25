package com.pim.message.service;

import com.pim.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pure rules for message list queries: LIKE escaping, sort parsing and criteria validation. */
class MessageQueryRulesTests {

	@Test
	void escapesLikeWildcardsSoTheyMatchLiterally() {
		assertThat(MessageSpecifications.escapeLike("100%_off\\now")).isEqualTo("100\\%\\_off\\\\now");
		assertThat(MessageSpecifications.escapeLike("plain text 한국어")).isEqualTo("plain text 한국어");
	}

	@Test
	void parsesSortIgnoringCase() {
		assertThat(MessageSort.parse("newest")).isEqualTo(MessageSort.NEWEST);
		assertThat(MessageSort.parse(" Oldest ")).isEqualTo(MessageSort.OLDEST);
		assertThatThrownBy(() -> MessageSort.parse("messageDate")).isInstanceOf(ApiException.class);
		assertThatThrownBy(() -> MessageSort.parse(null)).isInstanceOf(ApiException.class);
	}

	@Test
	void normalisesBlankQueryToNoFilter() {
		assertThat(new MessageSearchCriteria("   ", null, null).query()).isNull();
		assertThat(new MessageSearchCriteria("  milk ", null, null).query()).isEqualTo("milk");
	}

	@Test
	void requiresFromBeforeTo() {
		Instant t = Instant.parse("2026-01-18T00:00:00Z");
		assertThatThrownBy(() -> new MessageSearchCriteria(null, t, t)).isInstanceOf(ApiException.class);
		assertThat(new MessageSearchCriteria(null, t, t.plusSeconds(1)).from()).isEqualTo(t);
	}

}
