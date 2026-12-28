package com.pim.telegram.config;

import jakarta.validation.constraints.AssertTrue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.regex.Pattern;

/**
 * Telegram integration settings, bound from {@code pim.telegram.*}.
 *
 * @param webhookSecret  value Telegram sends in the
 *                       {@code X-Telegram-Bot-Api-Secret-Token} header. Telegram
 *                       allows 1-256 characters of {@code A-Z a-z 0-9 _ -}; at
 *                       least 32 are required here. The application refuses to
 *                       start without it.
 * @param botToken       token from @BotFather, used only to register the webhook
 * @param webhookBaseUrl public HTTPS address of this backend, without a path.
 *                       Empty: the webhook is not registered automatically.
 */
@Validated
@ConfigurationProperties(prefix = "pim.telegram")
public record TelegramProperties(String webhookSecret, String botToken, String webhookBaseUrl) {

	private static final Pattern WEBHOOK_SECRET = Pattern.compile("[A-Za-z0-9_-]{32,256}");

	/**
	 * Checked here rather than with a constraint on {@code webhookSecret} itself,
	 * because Spring Boot prints the rejected value of a constrained property when
	 * startup fails. This way it prints {@code false} instead of the secret.
	 */
	@AssertTrue(message = "TELEGRAM_WEBHOOK_SECRET must be set to 32-256 characters of A-Z, a-z, 0-9, _ or -")
	public boolean isWebhookSecretValid() {
		return webhookSecret != null && WEBHOOK_SECRET.matcher(webhookSecret).matches();
	}

	@Override
	public String toString() {
		// Never print the secret or the token, e.g. in startup failure reports.
		return "TelegramProperties[webhookSecret=****, botToken=****, webhookBaseUrl=" + webhookBaseUrl + "]";
	}

}
