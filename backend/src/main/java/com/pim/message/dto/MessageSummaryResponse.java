package com.pim.message.dto;

import com.pim.message.entity.MessageType;
import com.pim.message.entity.TelegramMessage;

import java.time.Instant;

/**
 * Message as shown in lists.
 *
 * @param text        original text exactly as received ({@code null} for non-text messages)
 * @param messageDate when the message was sent on Telegram (UTC)
 * @param createdAt   when this application stored it (UTC)
 */
public record MessageSummaryResponse(Long id, String text, MessageType messageType, Instant messageDate,
		Instant createdAt) {

	public static MessageSummaryResponse from(TelegramMessage message) {
		return new MessageSummaryResponse(message.getId(), message.getRawText(), message.getMessageType(),
				message.getMessageDate(), message.getCreatedAt());
	}

}
