package com.pim.telegram.service;

import com.pim.message.entity.MessageType;
import com.pim.message.entity.TelegramMessage;
import com.pim.message.repository.TelegramMessageRepository;
import com.pim.telegram.dto.TelegramIncomingMessage;
import com.pim.telegram.dto.TelegramIncomingMessage.TelegramChat;
import com.pim.telegram.dto.TelegramIncomingMessage.TelegramUser;
import com.pim.telegram.dto.TelegramUpdate;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramWebhookServiceTests {

	private static final long OWNER_TELEGRAM_ID = 111L;

	private static final long CHAT_ID = 222L;

	private static final long DATE = 1_768_705_445L; // 2026-01-18T03:04:05Z

	@Mock
	private TelegramMessageRepository messageRepository;

	@Mock
	private UserRepository userRepository;

	private TelegramWebhookService service;

	private User owner;

	@BeforeEach
	void setUp() {
		service = new TelegramWebhookService(messageRepository, userRepository);
		owner = new User("maya", "hash");
		owner.setTelegramUserId(OWNER_TELEGRAM_ID);
		lenient().when(userRepository.findByTelegramUserId(OWNER_TELEGRAM_ID)).thenReturn(Optional.of(owner));
	}

	@Test
	void storesTextMessageExactlyAsReceived() {
		String raw = "  Buy milk 🥛\r\n  - 2 bottles\t(ASAP)  ";

		WebhookResult result = service.handle(update(1L, textMessage(raw, OWNER_TELEGRAM_ID)));

		assertThat(result).isEqualTo(WebhookResult.STORED);
		ArgumentCaptor<TelegramMessage> saved = ArgumentCaptor.forClass(TelegramMessage.class);
		verify(messageRepository).saveAndFlush(saved.capture());
		TelegramMessage message = saved.getValue();
		assertThat(message.getRawText()).isEqualTo(raw);
		assertThat(message.getUser()).isSameAs(owner);
		assertThat(message.getTelegramUpdateId()).isEqualTo(1L);
		assertThat(message.getTelegramMessageId()).isEqualTo(10L);
		assertThat(message.getTelegramChatId()).isEqualTo(CHAT_ID);
		assertThat(message.getTelegramUserId()).isEqualTo(OWNER_TELEGRAM_ID);
		assertThat(message.getMessageType()).isEqualTo(MessageType.TEXT);
		assertThat(message.getMessageDate()).isEqualTo(Instant.parse("2026-01-18T03:04:05Z"));
	}

	@Test
	void ignoresUpdatesWithoutMessage() {
		assertThat(service.handle(update(1L, null))).isEqualTo(WebhookResult.IGNORED_NO_MESSAGE);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void ignoresAlreadyStoredUpdate() {
		when(messageRepository.existsByTelegramUpdateId(1L)).thenReturn(true);

		assertThat(service.handle(update(1L, textMessage("hi", OWNER_TELEGRAM_ID))))
				.isEqualTo(WebhookResult.DUPLICATE);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void treatsConcurrentDuplicateInsertAsDuplicate() {
		when(messageRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

		assertThat(service.handle(update(1L, textMessage("hi", OWNER_TELEGRAM_ID))))
				.isEqualTo(WebhookResult.DUPLICATE);
	}

	@Test
	void ignoresUnknownSender() {
		when(userRepository.findByTelegramUserId(999L)).thenReturn(Optional.empty());

		assertThat(service.handle(update(1L, textMessage("hi", 999L))))
				.isEqualTo(WebhookResult.IGNORED_UNAUTHORIZED);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void ignoresDisabledUser() {
		owner.setEnabled(false);

		assertThat(service.handle(update(1L, textMessage("hi", OWNER_TELEGRAM_ID))))
				.isEqualTo(WebhookResult.IGNORED_UNAUTHORIZED);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void ignoresBotSenders() {
		TelegramIncomingMessage fromBot = new TelegramIncomingMessage(10L, new TelegramUser(OWNER_TELEGRAM_ID, true),
				new TelegramChat(CHAT_ID, "private"), DATE, "hi", null, null, null, null, null, null);

		assertThat(service.handle(update(1L, fromBot))).isEqualTo(WebhookResult.IGNORED_UNAUTHORIZED);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void ignoresMessagesWithoutSender() {
		TelegramIncomingMessage anonymous = new TelegramIncomingMessage(10L, null,
				new TelegramChat(CHAT_ID, "channel"), DATE, "hi", null, null, null, null, null, null);

		assertThat(service.handle(update(1L, anonymous))).isEqualTo(WebhookResult.IGNORED_UNAUTHORIZED);
	}

	@Test
	void ignoresNonTextMessagesForNow() {
		TelegramIncomingMessage photo = new TelegramIncomingMessage(10L, new TelegramUser(OWNER_TELEGRAM_ID, false),
				new TelegramChat(CHAT_ID, "private"), DATE, null, List.of(Map.of("file_id", "abc")),
				null, null, null, null, null);

		assertThat(service.handle(update(1L, photo))).isEqualTo(WebhookResult.IGNORED_UNSUPPORTED_TYPE);
		verify(messageRepository, never()).saveAndFlush(any());
	}

	@Test
	void detectsMessageTypes() {
		assertThat(message(null, null, Map.of(), null).messageType()).isEqualTo(MessageType.VIDEO);
		assertThat(message(null, null, null, Map.of()).messageType()).isEqualTo(MessageType.VOICE);
		assertThat(message("", null, null, null).messageType()).isEqualTo(MessageType.TEXT);
		assertThat(message(null, null, null, null).messageType()).isEqualTo(MessageType.OTHER);
	}

	private static TelegramIncomingMessage message(String text, Object photo, Object video, Object voice) {
		return new TelegramIncomingMessage(10L, new TelegramUser(OWNER_TELEGRAM_ID, false),
				new TelegramChat(CHAT_ID, "private"), DATE, text, photo, video, null, null, voice, null);
	}

	private static TelegramIncomingMessage textMessage(String text, long fromId) {
		return new TelegramIncomingMessage(10L, new TelegramUser(fromId, false),
				new TelegramChat(CHAT_ID, "private"), DATE, text, null, null, null, null, null, null);
	}

	private static TelegramUpdate update(long updateId, TelegramIncomingMessage message) {
		return new TelegramUpdate(updateId, message);
	}

}
