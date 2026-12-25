package com.pim.message.service;

import com.pim.common.exception.ResourceNotFoundException;
import com.pim.common.response.PageResponse;
import com.pim.message.dto.MessageDetailResponse;
import com.pim.message.dto.MessageSummaryResponse;
import com.pim.message.entity.TelegramMessage;
import com.pim.message.repository.TelegramMessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reading and deleting a user's stored messages. Every operation is scoped to
 * the given user: another user's message behaves exactly like a missing one.
 * Messages are never modified.
 */
@Service
@Transactional(readOnly = true)
public class MessageService {

	private static final String RESOURCE = "Message";

	private final TelegramMessageRepository messageRepository;

	public MessageService(TelegramMessageRepository messageRepository) {
		this.messageRepository = messageRepository;
	}

	public PageResponse<MessageSummaryResponse> search(Long userId, MessageSearchCriteria criteria, MessageSort sort,
			int page, int size) {
		PageRequest pageRequest = PageRequest.of(page, size, sort.toSort());
		return PageResponse.from(
				messageRepository.findAll(MessageSpecifications.forUser(userId, criteria), pageRequest),
				MessageSummaryResponse::from);
	}

	public MessageDetailResponse get(Long userId, Long messageId) {
		return MessageDetailResponse.from(findOwned(userId, messageId));
	}

	@Transactional
	public void delete(Long userId, Long messageId) {
		messageRepository.delete(findOwned(userId, messageId));
	}

	private TelegramMessage findOwned(Long userId, Long messageId) {
		return messageRepository.findByIdAndUserId(messageId, userId)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE));
	}

}
