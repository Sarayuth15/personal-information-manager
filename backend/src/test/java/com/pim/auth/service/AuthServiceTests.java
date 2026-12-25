package com.pim.auth.service;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

	private static final String IP = "127.0.0.1";

	@Mock
	private AuthenticationManager authenticationManager;

	@Mock
	private LoginAttemptService loginAttemptService;

	@InjectMocks
	private AuthService authService;

	@Test
	void authenticatesAndResetsFailures() {
		Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated("maya", null, null);
		when(authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("maya", "pw")))
				.thenReturn(authenticated);

		assertThat(authService.authenticate(" maya ", "pw", IP)).isSameAs(authenticated);
		verify(loginAttemptService).recordSuccess("maya", IP);
	}

	@Test
	void wrongPasswordGivesGenericErrorAndCountsFailure() {
		when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

		assertUnauthorized(() -> authService.authenticate("maya", "wrong", IP));
		verify(loginAttemptService).recordFailure("maya", IP);
	}

	@Test
	void disabledAccountGivesTheSameGenericError() {
		when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));

		assertUnauthorized(() -> authService.authenticate("maya", "pw", IP));
	}

	/** E.g. the database is down: not the user's fault, so it must not lead to a lockout. */
	@Test
	void serverProblemIsNotReportedAsWrongPassword() {
		when(authenticationManager.authenticate(any()))
				.thenThrow(new InternalAuthenticationServiceException("Database unavailable"));

		assertThatThrownBy(() -> authService.authenticate("maya", "pw", IP))
				.isInstanceOf(InternalAuthenticationServiceException.class);
		verify(loginAttemptService, never()).recordFailure(any(), any());
	}

	@Test
	void lockedOutSkipsPasswordCheck() {
		doThrow(new ApiException(ErrorCode.TOO_MANY_REQUESTS, "Too many"))
				.when(loginAttemptService).checkAllowed("maya", IP);

		assertThatThrownBy(() -> authService.authenticate("maya", "pw", IP))
				.isInstanceOf(ApiException.class)
				.satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.TOO_MANY_REQUESTS));
		verifyNoInteractions(authenticationManager);
	}

	private static void assertUnauthorized(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
		assertThatThrownBy(call)
				.isInstanceOf(ApiException.class)
				.hasMessage(AuthService.INVALID_CREDENTIALS)
				.satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED));
	}

}
