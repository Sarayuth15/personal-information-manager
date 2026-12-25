package com.pim.telegram.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Telegram integration settings, bound from {@code pim.telegram.*}.
 *
 * @param webhookSecret value Telegram sends in the
 *                      {@code X-Telegram-Bot-Api-Secret-Token} header. Telegram
 *                      allows 1-256 characters of {@code A-Z a-z 0-9 _ -}; at
 *                      least 32 are required here. The application refuses to
 *                      start without it.
 */
@Validated
@ConfigurationProperties(prefix = "pim.telegram")
public record TelegramProperties(
		@NotBlank(message = "TELEGRAM_WEBHOOK_SECRET must be set")
		@Pattern(regexp = "[A-Za-z0-9_-]{32,256}",
				message = "TELEGRAM_WEBHOOK_SECRET must be 32-256 characters of A-Z, a-z, 0-9, _ or -")
		String webhookSecret) {

	@Override
	public String toString() {
		// Never print the secret, e.g. in startup failure reports.
		return "TelegramProperties[webhookSecret=****]";
	}

}
