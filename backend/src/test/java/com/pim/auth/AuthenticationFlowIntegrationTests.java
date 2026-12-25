package com.pim.auth;

import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full sign-in flow against MySQL with real BCrypt hashes, sessions and CSRF
 * cookies, exactly as a browser would use them.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthenticationFlowIntegrationTests {

	private static final String PASSWORD = "integration-test-password";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		User user = new User("auth-flow-user", passwordEncoder.encode(PASSWORD));
		user.setDisplayName("Flow User");
		userRepository.saveAndFlush(user);
	}

	@Test
	void signInUseApisAndSignOut() throws Exception {
		MockHttpSession session = new MockHttpSession();
		Cookie csrf = fetchCsrfCookie(session);

		MvcResult login = mockMvc.perform(post("/api/auth/login").session(session)
						.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"auth-flow-user\",\"password\":\"" + PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.displayName").value("Flow User"))
				.andReturn();
		Cookie rotatedCsrf = login.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.username").value("auth-flow-user"));
		mockMvc.perform(get("/api/messages").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));
		mockMvc.perform(get("/api/dashboard/stats").session(session).param("tz", "Asia/Bangkok"))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/auth/logout").session(session)
						.cookie(rotatedCsrf).header("X-XSRF-TOKEN", rotatedCsrf.getValue()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void wrongPasswordIsRejectedThenLockedOut() throws Exception {
		// Lockouts are kept in memory and do not roll back, so this test uses its own user.
		userRepository.saveAndFlush(new User("lockout-user", passwordEncoder.encode(PASSWORD)));
		MockHttpSession session = new MockHttpSession();
		Cookie csrf = fetchCsrfCookie(session);
		String body = "{\"username\":\"lockout-user\",\"password\":\"wrong-password\"}";

		for (int attempt = 0; attempt < 5; attempt++) {
			mockMvc.perform(post("/api/auth/login").session(session)
							.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
							.contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isUnauthorized());
		}
		// Even the correct password is refused while locked out.
		mockMvc.perform(post("/api/auth/login").session(session)
						.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"lockout-user\",\"password\":\"" + PASSWORD + "\"}"))
				.andExpect(status().isTooManyRequests());
	}

	/**
	 * MySQL's collation finds "auth-flow-user" for all of these. Accepting them
	 * would give every spelling its own failed-attempt counter and defeat the lockout.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "\u00e1uth-flow-user", "auth-flow-us\u00e9r", "auth\u200b-flow-user", "\uff41uth-flow-user" })
	void lookalikeUsernamesAreNotTheSameAccount(String lookalike) throws Exception {
		MockHttpSession session = new MockHttpSession();
		Cookie csrf = fetchCsrfCookie(session);

		mockMvc.perform(post("/api/auth/login").session(session)
						.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + lookalike + "\",\"password\":\"" + PASSWORD + "\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void usernameIgnoresCase() throws Exception {
		MockHttpSession session = new MockHttpSession();
		Cookie csrf = fetchCsrfCookie(session);

		mockMvc.perform(post("/api/auth/login").session(session)
						.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"Auth-Flow-USER\",\"password\":\"" + PASSWORD + "\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void unknownUserGetsTheSameErrorAsWrongPassword() throws Exception {
		MockHttpSession session = new MockHttpSession();
		Cookie csrf = fetchCsrfCookie(session);

		mockMvc.perform(post("/api/auth/login").session(session)
						.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"nobody-here\",\"password\":\"whatever-password\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.message").value("Invalid username or password"));
	}

	private Cookie fetchCsrfCookie(MockHttpSession session) throws Exception {
		return mockMvc.perform(get("/api/auth/csrf").session(session))
				.andExpect(status().isNoContent())
				.andReturn().getResponse().getCookie("XSRF-TOKEN");
	}

}
