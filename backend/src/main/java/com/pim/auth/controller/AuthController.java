package com.pim.auth.controller;

import com.pim.auth.config.SecurityConfig;
import com.pim.auth.dto.CurrentUserResponse;
import com.pim.auth.dto.LoginRequest;
import com.pim.auth.service.AuthService;
import com.pim.auth.service.AuthenticatedUser;
import com.pim.auth.service.SecurityCurrentUserProvider;
import com.pim.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sign-in for the web dashboard. Sign-out is handled by Spring Security's
 * logout filter at {@code POST /api/auth/logout}.
 */
@RestController
public class AuthController {

	private final AuthService authService;

	private final SecurityCurrentUserProvider currentUserProvider;

	private final SecurityContextRepository securityContextRepository;

	private final CookieCsrfTokenRepository csrfTokenRepository;

	private final SecurityContextHolderStrategy contextHolderStrategy = SecurityContextHolder
			.getContextHolderStrategy();

	public AuthController(AuthService authService, SecurityCurrentUserProvider currentUserProvider,
			SecurityContextRepository securityContextRepository, CookieCsrfTokenRepository csrfTokenRepository) {
		this.authService = authService;
		this.currentUserProvider = currentUserProvider;
		this.securityContextRepository = securityContextRepository;
		this.csrfTokenRepository = csrfTokenRepository;
	}

	/**
	 * Issues the {@code XSRF-TOKEN} cookie. Call once before the first
	 * state-changing request (including sign-in).
	 */
	@GetMapping(SecurityConfig.CSRF_PATH)
	public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
		csrfToken.getToken(); // Loading the deferred token writes the cookie.
		return ResponseEntity.noContent().build();
	}

	@PostMapping(SecurityConfig.LOGIN_PATH)
	public ApiResponse<CurrentUserResponse> login(@Valid @RequestBody LoginRequest login, HttpServletRequest request,
			HttpServletResponse response) {
		Authentication authentication = authService.authenticate(login.username(), login.password(),
				request.getRemoteAddr());

		// Prevent session fixation: never reuse a session that existed before sign-in.
		if (request.getSession(false) != null) {
			request.changeSessionId();
		}
		SecurityContext context = contextHolderStrategy.createEmptyContext();
		context.setAuthentication(authentication);
		contextHolderStrategy.setContext(context);
		securityContextRepository.saveContext(context, request, response);

		// Rotate the CSRF token so a token obtained before sign-in cannot be reused.
		csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(request), request, response);

		return ApiResponse.success(CurrentUserResponse.from((AuthenticatedUser) authentication.getPrincipal()));
	}

	@GetMapping("/api/auth/me")
	public ApiResponse<CurrentUserResponse> me() {
		return ApiResponse.success(CurrentUserResponse.from(currentUserProvider.currentUser()));
	}

}
