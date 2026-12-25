package com.pim.telegram.controller;

import com.pim.common.exception.ErrorCode;
import com.pim.common.web.JsonErrorWriter;
import com.pim.telegram.config.TelegramProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Rejects webhook requests whose {@code X-Telegram-Bot-Api-Secret-Token}
 * header does not match the configured secret, before the body is read.
 * The comparison is constant-time, and header values are never logged.
 */
@Component
@EnableConfigurationProperties(TelegramProperties.class)
public class TelegramWebhookSecretFilter extends OncePerRequestFilter {

	public static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

	private static final Logger log = LoggerFactory.getLogger(TelegramWebhookSecretFilter.class);

	/**
	 * Matches paths the way Spring MVC and Spring Security do. Comparing the raw
	 * URI instead would let an encoded path such as {@code /api/telegram/%77ebhook}
	 * reach the controller unchecked.
	 */
	private static final RequestMatcher WEBHOOK = PathPatternRequestMatcher.withDefaults()
			.matcher(TelegramWebhookController.WEBHOOK_PATH);

	private final byte[] expectedSecret;

	private final JsonErrorWriter errorWriter;

	public TelegramWebhookSecretFilter(TelegramProperties properties, JsonErrorWriter errorWriter) {
		this.expectedSecret = properties.webhookSecret().getBytes(StandardCharsets.UTF_8);
		this.errorWriter = errorWriter;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !WEBHOOK.matches(request);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String provided = request.getHeader(SECRET_HEADER);
		if (provided == null || !MessageDigest.isEqual(expectedSecret, provided.getBytes(StandardCharsets.UTF_8))) {
			log.warn("Rejected Telegram webhook request with missing or invalid secret token");
			errorWriter.write(response, ErrorCode.UNAUTHORIZED, "Invalid webhook secret token");
			return;
		}
		chain.doFilter(request, response);
	}

}
