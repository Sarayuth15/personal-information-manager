package com.pim.message.controller;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import com.pim.common.exception.ResourceNotFoundException;
import com.pim.common.response.PageResponse;
import com.pim.message.dto.MessageDetailResponse;
import com.pim.message.dto.MessageSummaryResponse;
import com.pim.message.entity.MessageType;
import com.pim.message.service.MessageSearchCriteria;
import com.pim.message.service.MessageService;
import com.pim.message.service.MessageSort;
import com.pim.support.WebSecurityTestConfig;
import com.pim.user.service.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MessageController.class)
@ActiveProfiles("test")
@Import(WebSecurityTestConfig.class)
@WithMockUser
class MessageControllerTests {

	private static final long USER_ID = 7L;

	private static final Instant SENT = Instant.parse("2026-01-18T03:04:05Z");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MessageService messageService;

	@MockitoBean
	private CurrentUserProvider currentUserProvider;

	@BeforeEach
	void setUp() {
		when(currentUserProvider.currentUserId()).thenReturn(USER_ID);
	}

	@Test
	void listsMessagesWithDefaults() throws Exception {
		MessageSummaryResponse summary = new MessageSummaryResponse(1L, "  raw 👋\ntext ", MessageType.TEXT, SENT, SENT);
		when(messageService.search(eq(USER_ID), any(), any(), anyInt(), anyInt()))
				.thenReturn(new PageResponse<>(List.of(summary), 0, 20, 1, 1, true, true));

		mockMvc.perform(get("/api/messages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.content[0].id").value(1))
				.andExpect(jsonPath("$.data.content[0].text").value("  raw 👋\ntext "))
				.andExpect(jsonPath("$.data.content[0].messageType").value("TEXT"))
				.andExpect(jsonPath("$.data.content[0].messageDate").value("2026-01-18T03:04:05Z"))
				.andExpect(jsonPath("$.data.totalElements").value(1));

		ArgumentCaptor<MessageSearchCriteria> criteria = ArgumentCaptor.forClass(MessageSearchCriteria.class);
		verify(messageService).search(eq(USER_ID), criteria.capture(), eq(MessageSort.NEWEST), eq(0), eq(20));
		assertThat(criteria.getValue()).isEqualTo(new MessageSearchCriteria(null, null, null));
	}

	@Test
	void passesSearchFiltersSortAndPaging() throws Exception {
		when(messageService.search(anyLong(), any(), any(), anyInt(), anyInt()))
				.thenReturn(new PageResponse<>(List.of(), 2, 5, 0, 0, false, true));

		mockMvc.perform(get("/api/messages")
						.param("q", " milk ")
						.param("from", "2026-01-01T00:00:00Z")
						.param("to", "2026-02-01T00:00:00Z")
						.param("sort", "OLDEST")
						.param("page", "2")
						.param("size", "5"))
				.andExpect(status().isOk());

		verify(messageService).search(USER_ID,
				new MessageSearchCriteria("milk", Instant.parse("2026-01-01T00:00:00Z"),
						Instant.parse("2026-02-01T00:00:00Z")),
				MessageSort.OLDEST, 2, 5);
	}

	@Test
	void rejectsPageSizeAboveLimit() throws Exception {
		mockMvc.perform(get("/api/messages").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.error.details[0].field").value("size"));
		verifyNoInteractions(messageService);
	}

	@Test
	void rejectsNegativePage() throws Exception {
		mockMvc.perform(get("/api/messages").param("page", "-1"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void rejectsOverlongSearchText() throws Exception {
		mockMvc.perform(get("/api/messages").param("q", "x".repeat(201)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("q"));
	}

	@Test
	void rejectsUnknownSort() throws Exception {
		mockMvc.perform(get("/api/messages").param("sort", "rawText"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.message").value("sort must be 'newest' or 'oldest'"));
	}

	@Test
	void rejectsInvalidDate() throws Exception {
		mockMvc.perform(get("/api/messages").param("from", "yesterday"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("from"));
	}

	@Test
	void rejectsFromAfterTo() throws Exception {
		mockMvc.perform(get("/api/messages")
						.param("from", "2026-02-01T00:00:00Z")
						.param("to", "2026-01-01T00:00:00Z"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.message").value("'from' must be before 'to'"));
	}

	@Test
	void returnsMessageDetail() throws Exception {
		when(messageService.get(USER_ID, 5L)).thenReturn(
				new MessageDetailResponse(5L, "hello", MessageType.TEXT, SENT, SENT, 10L, 20L, 30L, 40L));

		mockMvc.perform(get("/api/messages/5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(5))
				.andExpect(jsonPath("$.data.text").value("hello"))
				.andExpect(jsonPath("$.data.telegramChatId").value(20));
	}

	@Test
	void returns404ForMissingOrForeignMessage() throws Exception {
		when(messageService.get(USER_ID, 5L)).thenThrow(new ResourceNotFoundException("Message"));

		mockMvc.perform(get("/api/messages/5"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
	}

	@Test
	void rejectsNonPositiveId() throws Exception {
		mockMvc.perform(get("/api/messages/0")).andExpect(status().isBadRequest());
	}

	@Test
	void deletesMessage() throws Exception {
		mockMvc.perform(delete("/api/messages/5").with(csrf()))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		verify(messageService).delete(USER_ID, 5L);
	}

	@Test
	void deleteOfMissingMessageReturns404() throws Exception {
		doThrow(new ResourceNotFoundException("Message")).when(messageService).delete(USER_ID, 5L);

		mockMvc.perform(delete("/api/messages/5").with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	void returns401WhenNoCurrentUser() throws Exception {
		when(currentUserProvider.currentUserId())
				.thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "No user is signed in"));

		mockMvc.perform(get("/api/messages"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
		verify(messageService, never()).search(anyLong(), any(), any(), anyInt(), anyInt());
	}

	@Test
	@WithAnonymousUser
	void requiresSignIn() throws Exception {
		mockMvc.perform(get("/api/messages"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.error.message").value("Not signed in"));
		mockMvc.perform(get("/api/messages/5")).andExpect(status().isUnauthorized());

		verifyNoInteractions(messageService);
	}

	@Test
	void deleteRequiresCsrfToken() throws Exception {
		mockMvc.perform(delete("/api/messages/5"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
				.andExpect(jsonPath("$.error.message").value("Missing or invalid CSRF token"));

		verifyNoInteractions(messageService);
	}

}
