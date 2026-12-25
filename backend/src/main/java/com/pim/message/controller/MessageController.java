package com.pim.message.controller;

import com.pim.common.response.ApiResponse;
import com.pim.common.response.PageResponse;
import com.pim.message.dto.MessageDetailResponse;
import com.pim.message.dto.MessageSummaryResponse;
import com.pim.message.service.MessageSearchCriteria;
import com.pim.message.service.MessageService;
import com.pim.message.service.MessageSort;
import com.pim.user.service.CurrentUserProvider;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

	private final MessageService messageService;

	private final CurrentUserProvider currentUserProvider;

	public MessageController(MessageService messageService, CurrentUserProvider currentUserProvider) {
		this.messageService = messageService;
		this.currentUserProvider = currentUserProvider;
	}

	/**
	 * Lists the current user's messages.
	 *
	 * @param q    optional search text
	 * @param from optional ISO-8601 instant, inclusive (e.g. {@code 2026-01-18T00:00:00Z})
	 * @param to   optional ISO-8601 instant, exclusive
	 * @param sort {@code newest} (default) or {@code oldest}
	 * @param page zero-based page number
	 * @param size page size, 1-100
	 */
	@GetMapping
	public ApiResponse<PageResponse<MessageSummaryResponse>> list(
			@RequestParam(required = false) @Size(max = 200) String q,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(defaultValue = "newest") String sort,
			@RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		MessageSearchCriteria criteria = new MessageSearchCriteria(q, from, to);
		return ApiResponse.success(messageService.search(currentUserProvider.currentUserId(), criteria,
				MessageSort.parse(sort), page, size));
	}

	@GetMapping("/{id}")
	public ApiResponse<MessageDetailResponse> get(@PathVariable @Positive Long id) {
		return ApiResponse.success(messageService.get(currentUserProvider.currentUserId(), id));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
		messageService.delete(currentUserProvider.currentUserId(), id);
		return ResponseEntity.noContent().build();
	}

}
