package com.pim.telegram.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.pim.message.entity.MessageType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Subset of Telegram's
 * <a href="https://core.telegram.org/bots/api#message">Message</a> object.
 *
 * <p>The media fields are only checked for presence to determine the
 * {@link MessageType}; their contents are not used yet.
 *
 * @param date Unix time in seconds when the message was sent
 * @param text message text exactly as sent; {@code null} for non-text messages
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramIncomingMessage(
		@JsonProperty("message_id") @NotNull Long messageId,
		@JsonProperty("from") @Valid TelegramUser from,
		@JsonProperty("chat") @NotNull @Valid TelegramChat chat,
		@JsonProperty("date") @NotNull Long date,
		@JsonProperty("text") String text,
		@JsonProperty("photo") Object photo,
		@JsonProperty("video") Object video,
		@JsonProperty("document") Object document,
		@JsonProperty("audio") Object audio,
		@JsonProperty("voice") Object voice,
		@JsonProperty("sticker") Object sticker) {

	/** Type of this message, by which content field Telegram populated. */
	public MessageType messageType() {
		if (text != null) {
			return MessageType.TEXT;
		}
		if (photo != null) {
			return MessageType.PHOTO;
		}
		if (video != null) {
			return MessageType.VIDEO;
		}
		if (document != null) {
			return MessageType.DOCUMENT;
		}
		if (audio != null) {
			return MessageType.AUDIO;
		}
		if (voice != null) {
			return MessageType.VOICE;
		}
		if (sticker != null) {
			return MessageType.STICKER;
		}
		return MessageType.OTHER;
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record TelegramUser(
			@JsonProperty("id") @NotNull Long id,
			@JsonProperty("is_bot") boolean isBot) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record TelegramChat(
			@JsonProperty("id") @NotNull Long id,
			@JsonProperty("type") String type) {
	}

}
