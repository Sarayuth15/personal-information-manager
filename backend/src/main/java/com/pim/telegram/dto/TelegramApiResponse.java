package com.pim.telegram.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Outcome of a Telegram Bot API call.
 *
 * @param description human-readable result; explains the problem when {@code ok}
 *                    is {@code false}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramApiResponse(
		@JsonProperty("ok") boolean ok,
		@JsonProperty("description") String description) {

	public static TelegramApiResponse failure(String description) {
		return new TelegramApiResponse(false, description);
	}

}
