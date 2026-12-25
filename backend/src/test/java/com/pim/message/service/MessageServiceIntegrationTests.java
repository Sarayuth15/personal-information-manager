package com.pim.message.service;

import com.pim.common.exception.ResourceNotFoundException;
import com.pim.common.response.PageResponse;
import com.pim.message.dto.MessageSummaryResponse;
import com.pim.message.entity.MessageType;
import com.pim.message.entity.TelegramMessage;
import com.pim.message.repository.TelegramMessageRepository;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Search, filtering, sorting, paging, ownership and delete against MySQL. Each test rolls back. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MessageServiceIntegrationTests {

	private static final String HASH = "$2a$10$abcdefghijklmnopqrstuuJ0yQe2bS3fV1uX9mY8lK7jH6gF5dE4";

	private static final MessageSearchCriteria ALL = new MessageSearchCriteria(null, null, null);

	@Autowired
	private MessageService messageService;

	@Autowired
	private TelegramMessageRepository messageRepository;

	@Autowired
	private UserRepository userRepository;

	private User maya;

	private User alex;

	private long nextUpdateId = 50_000;

	@BeforeEach
	void setUp() {
		maya = userRepository.save(new User("svc-test-maya", HASH));
		alex = userRepository.save(new User("svc-test-alex", HASH));
		store(maya, "Buy MILK and eggs", "2026-01-10T08:00:00Z");
		store(maya, "Meeting notes: café budget", "2026-01-15T09:00:00Z");
		store(maya, "100% done_with report", "2026-01-20T10:00:00Z");
		store(maya, "milk again", "2026-01-25T11:00:00Z");
		store(alex, "alex's milk", "2026-01-15T12:00:00Z");
	}

	@Test
	void listsOnlyTheUsersMessagesNewestFirst() {
		PageResponse<MessageSummaryResponse> page = messageService.search(maya.getId(), ALL, MessageSort.NEWEST, 0, 20);

		assertThat(page.totalElements()).isEqualTo(4);
		assertThat(page.content()).extracting(MessageSummaryResponse::text)
				.containsExactly("milk again", "100% done_with report", "Meeting notes: café budget",
						"Buy MILK and eggs");
	}

	@Test
	void sortsOldestFirst() {
		assertThat(messageService.search(maya.getId(), ALL, MessageSort.OLDEST, 0, 20).content().getFirst().text())
				.isEqualTo("Buy MILK and eggs");
	}

	@Test
	void searchIgnoresCaseAndAccents() {
		assertThat(texts(new MessageSearchCriteria("milk", null, null)))
				.containsExactly("milk again", "Buy MILK and eggs");
		assertThat(texts(new MessageSearchCriteria("CAFE", null, null)))
				.containsExactly("Meeting notes: café budget");
	}

	@Test
	void searchTreatsWildcardsLiterally() {
		assertThat(texts(new MessageSearchCriteria("100%", null, null))).containsExactly("100% done_with report");
		assertThat(texts(new MessageSearchCriteria("e_w", null, null))).containsExactly("100% done_with report");
		assertThat(texts(new MessageSearchCriteria("%", null, null))).containsExactly("100% done_with report");
	}

	@Test
	void filtersByDateRangeWithExclusiveEnd() {
		MessageSearchCriteria january15To20 = new MessageSearchCriteria(null,
				Instant.parse("2026-01-15T09:00:00Z"), Instant.parse("2026-01-20T10:00:00Z"));

		assertThat(texts(january15To20)).containsExactly("Meeting notes: café budget");
	}

	/** Years MySQL cannot store must not cause an error; they simply set no limit. */
	@Test
	void acceptsDatesBeyondTheDatabaseRange() {
		assertThat(texts(new MessageSearchCriteria(null, Instant.parse("-5000-01-01T00:00:00Z"),
				Instant.parse("+10000-01-01T00:00:00Z")))).hasSize(4);
		assertThat(texts(new MessageSearchCriteria(null, Instant.parse("+10000-01-01T00:00:00Z"), null))).isEmpty();
	}

	@Test
	void paginates() {
		PageResponse<MessageSummaryResponse> second = messageService.search(maya.getId(), ALL, MessageSort.NEWEST, 1, 3);

		assertThat(second.content()).extracting(MessageSummaryResponse::text).containsExactly("Buy MILK and eggs");
		assertThat(second.totalPages()).isEqualTo(2);
		assertThat(second.last()).isTrue();
	}

	@Test
	void cannotReadOrDeleteAnotherUsersMessage() {
		Long alexMessageId = messageService.search(alex.getId(), ALL, MessageSort.NEWEST, 0, 1).content().getFirst().id();

		assertThatThrownBy(() -> messageService.get(maya.getId(), alexMessageId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> messageService.delete(maya.getId(), alexMessageId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThat(messageRepository.existsById(alexMessageId)).isTrue();
	}

	@Test
	void deletesOwnMessage() {
		Long id = messageService.search(maya.getId(), ALL, MessageSort.NEWEST, 0, 1).content().getFirst().id();

		messageService.delete(maya.getId(), id);

		assertThat(messageRepository.existsById(id)).isFalse();
		assertThatThrownBy(() -> messageService.get(maya.getId(), id)).isInstanceOf(ResourceNotFoundException.class);
	}

	private java.util.List<String> texts(MessageSearchCriteria criteria) {
		return messageService.search(maya.getId(), criteria, MessageSort.NEWEST, 0, 20).content().stream()
				.map(MessageSummaryResponse::text)
				.toList();
	}

	private void store(User user, String text, String sentAt) {
		long id = nextUpdateId++;
		messageRepository.save(new TelegramMessage(user, id, id, 1L, 1L, MessageType.TEXT, text, Instant.parse(sentAt)));
	}

}
