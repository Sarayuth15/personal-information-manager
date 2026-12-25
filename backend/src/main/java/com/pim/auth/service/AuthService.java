package com.pim.auth.service;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Verifies sign-in credentials with brute-force protection.
 *
 * <p>Every failure (unknown user, wrong password, disabled account) returns
 * the same message, so responses do not reveal which usernames exist.
 * Passwords are never logged.
 */
@Service
public class AuthService {

	static final String INVALID_CREDENTIALS = "Invalid username or password";

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	private final AuthenticationManager authenticationManager;

	private final LoginAttemptService loginAttemptService;

	public AuthService(AuthenticationManager authenticationManager, LoginAttemptService loginAttemptService) {
		this.authenticationManager = authenticationManager;
		this.loginAttemptService = loginAttemptService;
	}

	/**
	 * @return the authenticated user's {@link Authentication}
	 * @throws ApiException {@code TOO_MANY_REQUESTS} while locked out, or
	 *         {@code UNAUTHORIZED} for any credential failure
	 */
	public Authentication authenticate(String username, String password, String clientIp) {
		String name = username.trim();
		loginAttemptService.checkAllowed(name, clientIp);
		try {
			Authentication authentication = authenticationManager
					.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(name, password));
			loginAttemptService.recordSuccess(name, clientIp);
			log.info("User '{}' signed in", name);
			return authentication;
		}
		catch (InternalAuthenticationServiceException ex) {
			// The password could not be checked (e.g. database down). Reported as a
			// server error, and not counted as a failed attempt.
			throw ex;
		}
		catch (AuthenticationException ex) {
			loginAttemptService.recordFailure(name, clientIp);
			log.warn("Failed sign-in for username '{}' from {}", withoutLineBreaks(name), clientIp);
			throw new ApiException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS);
		}
	}

	/** Keeps a submitted username from forging extra log lines. */
	private static String withoutLineBreaks(String value) {
		return value.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", "_");
	}

}
