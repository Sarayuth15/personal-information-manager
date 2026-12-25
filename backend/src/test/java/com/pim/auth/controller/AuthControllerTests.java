package com.pim.auth.controller;

import com.pim.auth.service.AuthService;
import com.pim.auth.service.AuthenticatedUser;
import com.pim.auth.service.SecurityCurrentUserProvider;
import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import com.pim.support.WebSecurityTestConfig;
import com.pim.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@ActiveProfiles("test")
@Import({ WebSecurityTestConfig.class, SecurityCurrentUserProvider.class })
class AuthControllerTests {

	private static final String LOGIN_BODY = "{\"username\":\"maya\",\"password\":\"correct-horse-battery\"}";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	/**
	 * Needs a fresh context: spring-security-test's {@code csrf()} post-processor,
	 * used by other tests here, replaces the CSRF repository inside the cached
	 * context, after which the real cookie is no longer written.
	 */
	@Test
	@DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
	void csrfEndpointIssuesReadableTokenCookie() throws Exception {
		mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isNoContent())
				.andExpect(cookie().exists("XSRF-TOKEN"))
				.andExpect(cookie().httpOnly("XSRF-TOKEN", false));
	}

	@Test
	void signsInAndStoresAuthenticationInSession() throws Exception {
		AuthenticatedUser user = user(42L, "maya", "Maya");
		when(authService.authenticate("maya", "correct-horse-battery", "127.0.0.1"))
				.thenReturn(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));

		mockMvc.perform(post("/api/auth/login").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(42))
				.andExpect(jsonPath("$.data.username").value("maya"))
				.andExpect(jsonPath("$.data.displayName").value("Maya"))
				.andExpect(jsonPath("$.data.password").doesNotExist())
				.andExpect(request().sessionAttribute("SPRING_SECURITY_CONTEXT", notNullValue()))
				// CSRF token is rotated on sign-in.
				.andExpect(cookie().exists("XSRF-TOKEN"));
	}

	@Test
	void signInRequiresCsrfToken() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error.message").value("Missing or invalid CSRF token"));

		verifyNoInteractions(authService);
	}

	@Test
	void wrongCredentialsGive401() throws Exception {
		when(authService.authenticate(anyString(), anyString(), anyString()))
				.thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Invalid username or password"));

		MvcResult result = mockMvc.perform(post("/api/auth/login").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.message").value("Invalid username or password"))
				.andReturn();

		assertThat(result.getRequest().getSession(false)).satisfiesAnyOf(
				session -> assertThat(session).isNull(),
				session -> assertThat(session.getAttribute("SPRING_SECURITY_CONTEXT")).isNull());
	}

	@Test
	void lockedOutGives429() throws Exception {
		when(authService.authenticate(anyString(), anyString(), anyString()))
				.thenThrow(new ApiException(ErrorCode.TOO_MANY_REQUESTS, "Too many failed sign-in attempts."));

		mockMvc.perform(post("/api/auth/login").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.error.code").value("TOO_MANY_REQUESTS"));
	}

	@Test
	void validatesSignInRequest() throws Exception {
		mockMvc.perform(post("/api/auth/login").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"\",\"password\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details.length()").value(2));

		verifyNoInteractions(authService);
	}

	@Test
	void meRequiresSignIn() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.message").value("Not signed in"));
	}

	@Test
	void meReturnsSignedInUser() throws Exception {
		AuthenticatedUser user = user(42L, "maya", "Maya");

		mockMvc.perform(get("/api/auth/me").with(authentication(
						UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(42))
				.andExpect(jsonPath("$.data.username").value("maya"));
	}

	@Test
	void logoutEndsSession() throws Exception {
		AuthenticatedUser user = user(42L, "maya", "Maya");

		mockMvc.perform(post("/api/auth/logout").with(csrf()).with(authentication(
						UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()))))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("PIM_SESSION", 0));
	}

	@Test
	void logoutRequiresCsrfToken() throws Exception {
		mockMvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
	}

	@Test
	void allowsCorsFromConfiguredOrigin() throws Exception {
		mockMvc.perform(options("/api/messages")
						.header(HttpHeaders.ORIGIN, "http://localhost:3000")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "DELETE")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "X-XSRF-TOKEN"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
	}

	@Test
	void rejectsCorsFromOtherOrigins() throws Exception {
		mockMvc.perform(options("/api/messages")
						.header(HttpHeaders.ORIGIN, "https://evil.example")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}

	@Test
	void sendsSecurityHeaders() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")));
	}

	private static AuthenticatedUser user(Long id, String username, String displayName) {
		User entity = new User(username, "$2a$10$hash");
		entity.setDisplayName(displayName);
		ReflectionTestUtils.setField(entity, "id", id);
		AuthenticatedUser user = AuthenticatedUser.from(entity);
		user.eraseCredentials();
		return user;
	}

}
