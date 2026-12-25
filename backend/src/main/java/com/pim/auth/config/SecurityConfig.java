package com.pim.auth.config;

import com.pim.common.exception.ErrorCode;
import com.pim.common.web.JsonErrorWriter;
import com.pim.telegram.controller.TelegramWebhookController;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * HTTP security for the API.
 *
 * <ul>
 * <li><b>Public:</b> health check, Telegram webhook (protected by its secret
 * token instead), CSRF token and sign-in. Everything else requires a signed-in
 * session.</li>
 * <li><b>Sessions:</b> server-side HTTP session in an {@code HttpOnly},
 * {@code SameSite=Lax} cookie (see {@code server.servlet.session.*}).</li>
 * <li><b>CSRF:</b> required for every state-changing request except the
 * webhook. The token is in the readable {@code XSRF-TOKEN} cookie and must be
 * sent back in the {@code X-XSRF-TOKEN} header.</li>
 * <li><b>CORS:</b> only the configured origins, with credentials.</li>
 * <li><b>Errors:</b> 401 and 403 use the standard {@code ApiResponse} JSON.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PimSecurityProperties.class)
public class SecurityConfig {

	public static final String LOGIN_PATH = "/api/auth/login";

	public static final String LOGOUT_PATH = "/api/auth/logout";

	public static final String CSRF_PATH = "/api/auth/csrf";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource,
			CookieCsrfTokenRepository csrfTokenRepository, SecurityContextRepository securityContextRepository,
			JsonErrorWriter errorWriter) throws Exception {
		http
			.cors(cors -> cors.configurationSource(corsConfigurationSource))
			.csrf(csrf -> csrf
				.spa()
				.csrfTokenRepository(csrfTokenRepository)
				.ignoringRequestMatchers(TelegramWebhookController.WEBHOOK_PATH))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(HttpMethod.GET, "/actuator/health", CSRF_PATH).permitAll()
				.requestMatchers(HttpMethod.POST, TelegramWebhookController.WEBHOOK_PATH, LOGIN_PATH).permitAll()
				.anyRequest().authenticated())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
			.securityContext(context -> context.securityContextRepository(securityContextRepository))
			.exceptionHandling(errors -> errors
				.authenticationEntryPoint((request, response, ex) ->
						errorWriter.write(response, ErrorCode.UNAUTHORIZED, "Not signed in"))
				.accessDeniedHandler((request, response, ex) -> errorWriter.write(response, ErrorCode.FORBIDDEN,
						ex instanceof CsrfException ? "Missing or invalid CSRF token" : "Access denied")))
			.logout(logout -> logout
				.logoutUrl(LOGOUT_PATH)
				.logoutSuccessHandler((request, response, authentication) ->
						response.setStatus(HttpStatus.NO_CONTENT.value()))
				.invalidateHttpSession(true)
				.clearAuthentication(true)
				.deleteCookies("PIM_SESSION"))
			.headers(headers -> headers
				// The backend only serves JSON, never HTML.
				.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'")))
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.requestCache(AbstractHttpConfigurer::disable);
		return http.build();
	}

	/** Readable by the frontend so it can echo the token in {@code X-XSRF-TOKEN}. */
	@Bean
	CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookieCustomizer(cookie -> cookie.sameSite("Lax"));
		return repository;
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(PimSecurityProperties properties) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(List.copyOf(properties.allowedOrigins()));
		cors.setAllowedMethods(List.of("GET", "POST", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
		cors.setAllowCredentials(true);
		cors.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", cors);
		return source;
	}

}
