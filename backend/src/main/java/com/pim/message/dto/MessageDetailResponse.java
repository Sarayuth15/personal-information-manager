package com.pim.message.dto;

import com.pim.message.entity.MessageType;
import com.pim.message.entity.TelegramMessage;

import java.time.Instant;

/** Full message, including its Telegram identifiers. */
public record MessageDetailResponse(
		Long id,
		String text,
		MessageType messageType,
		Instant messageDate,
		Instant createdAt,
		Long telegramMessageId,
		Long telegramChatId,
		Long telegramUpdateId,
		Long telegramUserId) {

	public static MessageDetailResponse from(TelegramMessage message) {
		return new MessageDetailResponse(message.getId(), message.getRawText(), message.getMessageType(),
				message.getMessageDate(), message.getCreatedAt(), message.getTelegramMessageId(),
				message.getTelegramChatId(), message.getTelegramUpdateId(), message.getTelegramUserId());
	}

}
