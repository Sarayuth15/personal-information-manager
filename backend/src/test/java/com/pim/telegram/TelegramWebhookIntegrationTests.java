package com.pim.telegram;

import com.pim.message.entity.TelegramMessage;
import com.pim.message.repository.TelegramMessageRepository;
import com.pim.telegram.controller.TelegramWebhookController;
import com.pim.telegram.controller.TelegramWebhookSecretFilter;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end webhook flow against MySQL: secret filter, JSON binding,
 * authorization, storage and duplicate prevention. Each test rolls back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TelegramWebhookIntegrationTests {

	private static final String SECRET = "test-webhook-secret-0123456789abcdef";

	private static final long OWNER_TELEGRAM_ID = 7_000_000_001L;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private TelegramMessageRepository messageRepository;

	@Autowired
	private EntityManager entityManager;

	private User owner;

	@BeforeEach
	void setUp() {
		owner = new User("webhook-test-owner", "$2a$10$abcdefghijklmnopqrstuuJ0yQe2bS3fV1uX9mY8lK7jH6gF5dE4");
		owner.setTelegramUserId(OWNER_TELEGRAM_ID);
		owner = userRepository.saveAndFlush(owner);
	}

	@Test
	void storesTextMessageExactlyAndIgnoresRedelivery() throws Exception {
		String update = textUpdate(9_001L, OWNER_TELEGRAM_ID, "  Note to self:\\n한국어 ✅ \\\"quoted\\\"  ");

		send(update);
		send(update); // Telegram retry of the same update

		entityManager.clear();
		List<TelegramMessage> stored = messageRepository.findAll().stream()
				.filter(m -> m.getTelegramUpdateId() == 9_001L)
				.toList();
		assertThat(stored).hasSize(1);
		TelegramMessage message = stored.getFirst();
		assertThat(message.getRawText()).isEqualTo("  Note to self:\n한국어 ✅ \"quoted\"  ");
		assertThat(message.getUser().getId()).isEqualTo(owner.getId());
		assertThat(message.getTelegramChatId()).isEqualTo(OWNER_TELEGRAM_ID);
		assertThat(message.getMessageDate()).isEqualTo(Instant.ofEpochSecond(1_768_705_445L));
	}

	@Test
	void doesNotStoreMessagesFromUnknownSenders() throws Exception {
		send(textUpdate(9_002L, 123L, "intruder"));

		assertThat(messageRepository.existsByTelegramUpdateId(9_002L)).isFalse();
	}

	@Test
	void doesNotStoreWithoutValidSecret() throws Exception {
		mockMvc.perform(post(TelegramWebhookController.WEBHOOK_PATH)
						.header(TelegramWebhookSecretFilter.SECRET_HEADER, "wrong-secret")
						.contentType(MediaType.APPLICATION_JSON)
						.content(textUpdate(9_003L, OWNER_TELEGRAM_ID, "hi")))
				.andExpect(status().isUnauthorized());

		assertThat(messageRepository.existsByTelegramUpdateId(9_003L)).isFalse();
	}

	private void send(String update) throws Exception {
		mockMvc.perform(post(TelegramWebhookController.WEBHOOK_PATH)
						.header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET)
						.contentType(MediaType.APPLICATION_JSON)
						.content(update))
				.andExpect(status().isOk());
	}

	private static String textUpdate(long updateId, long fromId, String jsonEscapedText) {
		return """
				{
				  "update_id": %d,
				  "message": {
				    "message_id": %d,
				    "from": { "id": %d, "is_bot": false, "first_name": "Test" },
				    "chat": { "id": %d, "type": "private" },
				    "date": 1768705445,
				    "text": "%s"
				  }
				}
				""".formatted(updateId, updateId, fromId, fromId, jsonEscapedText);
	}

}
