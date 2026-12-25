package com.pim.telegram.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Subset of Telegram's
 * <a href="https://core.telegram.org/bots/api#update">Update</a> object.
 * Fields this application does not use are ignored.
 *
 * @param updateId unique, increasing update identifier
 * @param message  new incoming message; {@code null} for other update kinds
 *                 (edited messages, channel posts, callbacks, ...)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramUpdate(
		@JsonProperty("update_id") @NotNull Long updateId,
		@JsonProperty("message") @Valid TelegramIncomingMessage message) {
}
