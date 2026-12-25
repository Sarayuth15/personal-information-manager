package com.pim.telegram.service;

import com.pim.message.entity.MessageType;
import com.pim.message.entity.TelegramMessage;
import com.pim.message.repository.TelegramMessageRepository;
import com.pim.telegram.dto.TelegramIncomingMessage;
import com.pim.telegram.dto.TelegramUpdate;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Processes Telegram webhook updates and stores new text messages exactly as
 * received.
 *
 * <p>Processing order:
 * <ol>
 * <li>Updates without a new message are ignored.</li>
 * <li>Already-stored update IDs are ignored (Telegram retries deliveries).</li>
 * <li>Messages from bots, or from Telegram accounts not linked to an enabled
 * user, are ignored.</li>
 * <li>Only {@link MessageType#TEXT} messages are stored for now.</li>
 * </ol>
 *
 * <p>Message text is never transformed and never logged.
 */
@Service
public class TelegramWebhookService {

	private static final Logger log = LoggerFactory.getLogger(TelegramWebhookService.class);

	private final TelegramMessageRepository messageRepository;

	private final UserRepository userRepository;

	public TelegramWebhookService(TelegramMessageRepository messageRepository, UserRepository userRepository) {
		this.messageRepository = messageRepository;
		this.userRepository = userRepository;
	}

	public WebhookResult handle(TelegramUpdate update) {
		TelegramIncomingMessage message = update.message();
		if (message == null) {
			log.debug("Ignoring update {}: no new message", update.updateId());
			return WebhookResult.IGNORED_NO_MESSAGE;
		}

		if (messageRepository.existsByTelegramUpdateId(update.updateId())) {
			log.debug("Ignoring update {}: already stored", update.updateId());
			return WebhookResult.DUPLICATE;
		}

		Optional<User> owner = findAuthorizedUser(message);
		if (owner.isEmpty()) {
			log.warn("Ignoring update {}: sender is not an authorized Telegram user", update.updateId());
			return WebhookResult.IGNORED_UNAUTHORIZED;
		}

		MessageType type = message.messageType();
		if (type != MessageType.TEXT) {
			log.info("Ignoring update {}: {} messages are not stored yet", update.updateId(), type);
			return WebhookResult.IGNORED_UNSUPPORTED_TYPE;
		}

		TelegramMessage entity = new TelegramMessage(owner.get(), update.updateId(), message.messageId(),
				message.chat().id(), message.from().id(), type, message.text(),
				Instant.ofEpochSecond(message.date()));
		try {
			messageRepository.saveAndFlush(entity);
		}
		catch (DataIntegrityViolationException ex) {
			// Usually a concurrent delivery of the same update stored it first; the
			// unique constraints on update ID / (chat, message) ID guarantee one row.
			if (messageRepository.existsByTelegramUpdateId(update.updateId())) {
				log.debug("Ignoring update {}: stored concurrently", update.updateId());
			}
			else {
				// Not a redelivery, so a message is being lost. A retry could never succeed.
				log.warn("Update {} was not stored: its chat and message ID belong to an earlier message."
						+ " This happens after switching to a different bot", update.updateId());
			}
			return WebhookResult.DUPLICATE;
		}
		log.info("Stored Telegram message for update {}", update.updateId());
		return WebhookResult.STORED;
	}

	private Optional<User> findAuthorizedUser(TelegramIncomingMessage message) {
		if (message.from() == null || message.from().isBot()) {
			return Optional.empty();
		}
		return userRepository.findByTelegramUserId(message.from().id()).filter(User::isEnabled);
	}

}
