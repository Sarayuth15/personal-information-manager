package com.pim.auth.service;

import com.pim.auth.config.PimSecurityProperties;
import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing: after {@code maxLoginFailures} failed
 * sign-ins for the same username from the same IP within the lockout window,
 * further attempts are refused until the window has passed.
 *
 * <p>Keyed by username <em>and</em> IP so that someone else cannot lock the
 * owner out from a different address. State is in memory, which suits this
 * single-instance application; it resets on restart.
 */
@Service
@EnableConfigurationProperties(PimSecurityProperties.class)
public class LoginAttemptService {

	private static final int PRUNE_THRESHOLD = 10_000;

	private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

	private final int maxFailures;

	private final Duration lockout;

	private final Clock clock;

	public LoginAttemptService(PimSecurityProperties properties, Clock clock) {
		this.maxFailures = properties.maxLoginFailures();
		this.lockout = properties.loginLockout();
		this.clock = clock;
	}

	/** @throws ApiException with {@code TOO_MANY_REQUESTS} while the key is locked out */
	public void checkAllowed(String username, String clientIp) {
		Attempts current = attempts.get(key(username, clientIp));
		if (current != null && current.isLocked(clock.instant(), maxFailures, lockout)) {
			throw new ApiException(ErrorCode.TOO_MANY_REQUESTS,
					"Too many failed sign-in attempts. Try again in " + lockout.toMinutes() + " minutes.");
		}
	}

	public void recordFailure(String username, String clientIp) {
		Instant now = clock.instant();
		if (attempts.size() > PRUNE_THRESHOLD) {
			attempts.values().removeIf(a -> a.isExpired(now, lockout));
		}
		attempts.compute(key(username, clientIp),
				(k, current) -> current == null || current.isExpired(now, lockout)
						? new Attempts(1, now)
						: new Attempts(current.failures() + 1, now));
	}

	public void recordSuccess(String username, String clientIp) {
		attempts.remove(key(username, clientIp));
	}

	private static String key(String username, String clientIp) {
		return username.trim().toLowerCase(Locale.ROOT) + '|' + clientIp;
	}

	/** Failure count and time of the most recent failure. */
	private record Attempts(int failures, Instant lastFailure) {

		boolean isExpired(Instant now, Duration lockout) {
			return !now.isBefore(lastFailure.plus(lockout));
		}

		boolean isLocked(Instant now, int maxFailures, Duration lockout) {
			return failures >= maxFailures && !isExpired(now, lockout);
		}

	}

}
