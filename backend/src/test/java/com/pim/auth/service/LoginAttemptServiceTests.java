package com.pim.auth.service;

import com.pim.auth.config.PimSecurityProperties;
import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTests {

	private static final String IP = "127.0.0.1";

	private final MutableClock clock = new MutableClock(Instant.parse("2026-01-18T00:00:00Z"));

	private final LoginAttemptService service = new LoginAttemptService(
			new PimSecurityProperties(List.of("http://localhost:3000"), 3, Duration.ofMinutes(15)), clock);

	@Test
	void locksOutAfterMaxFailures() {
		fail(3);

		assertThatThrownBy(() -> service.checkAllowed("maya", IP))
				.isInstanceOf(ApiException.class)
				.satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.TOO_MANY_REQUESTS));
	}

	@Test
	void allowsAttemptsBelowTheLimit() {
		fail(2);

		assertThatCode(() -> service.checkAllowed("maya", IP)).doesNotThrowAnyException();
	}

	@Test
	void lockoutExpires() {
		fail(3);
		clock.advance(Duration.ofMinutes(15));

		assertThatCode(() -> service.checkAllowed("maya", IP)).doesNotThrowAnyException();
	}

	@Test
	void failuresOutsideTheWindowStartAFreshCount() {
		fail(2);
		clock.advance(Duration.ofMinutes(16));
		fail(2);

		assertThatCode(() -> service.checkAllowed("maya", IP)).doesNotThrowAnyException();
	}

	@Test
	void successResetsFailures() {
		fail(2);
		service.recordSuccess("maya", IP);
		fail(2);

		assertThatCode(() -> service.checkAllowed("maya", IP)).doesNotThrowAnyException();
	}

	@Test
	void usernameIsCaseInsensitiveButIpsAreSeparate() {
		fail(3);

		assertThatThrownBy(() -> service.checkAllowed(" MAYA ", IP)).isInstanceOf(ApiException.class);
		assertThatCode(() -> service.checkAllowed("maya", "203.0.113.9")).doesNotThrowAnyException();
	}

	private void fail(int times) {
		for (int i = 0; i < times; i++) {
			service.recordFailure("maya", IP);
		}
	}

	private static final class MutableClock extends Clock {

		private Instant now;

		MutableClock(Instant now) {
			this.now = now;
		}

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}

	}

}
