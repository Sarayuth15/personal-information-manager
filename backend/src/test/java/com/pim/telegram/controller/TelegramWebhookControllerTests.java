package com.pim.telegram.controller;

import com.pim.support.WebSecurityTestConfig;
import com.pim.telegram.config.TelegramProperties;
import com.pim.telegram.dto.TelegramUpdate;
import com.pim.telegram.service.TelegramWebhookService;
import com.pim.telegram.service.WebhookResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StringUtils;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TelegramWebhookController.class)
@ActiveProfiles("test")
@Import(WebSecurityTestConfig.class)
class TelegramWebhookControllerTests {

	/** Matches pim.telegram.webhook-secret in application-test.yml. */
	private static final String SECRET = "test-webhook-secret-0123456789abcdef";

	private static final String URL = TelegramWebhookController.WEBHOOK_PATH;

	private static final String TEXT_UPDATE = """
			{
			  "update_id": 1001,
			  "message": {
			    "message_id": 10,
			    "from": { "id": 111, "is_bot": false, "first_name": "Maya" },
			    "chat": { "id": 222, "type": "private" },
			    "date": 1768705445,
			    "text": "  Hello 👋\\nworld  ",
			    "entities": []
			  },
			  "some_future_field": true
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private TelegramProperties properties;

	@MockitoBean
	private TelegramWebhookService webhookService;

	/** Otherwise running the tests could change the real bot's webhook. Values are not printed on failure. */
	@Test
	void testProfileIgnoresRealBotSettings() {
		assertThat(StringUtils.hasText(properties.botToken())).isFalse();
		assertThat(StringUtils.hasText(properties.webhookBaseUrl())).isFalse();
	}

	@Test
	void acceptsUpdateWithValidSecret() throws Exception {
		when(webhookService.handle(any())).thenReturn(WebhookResult.STORED);

		mockMvc.perform(post(URL).header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET)
						.contentType(MediaType.APPLICATION_JSON).content(TEXT_UPDATE))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		ArgumentCaptor<TelegramUpdate> update = ArgumentCaptor.forClass(TelegramUpdate.class);
		verify(webhookService).handle(update.capture());
		assertThat(update.getValue().updateId()).isEqualTo(1001L);
		assertThat(update.getValue().message().text()).isEqualTo("  Hello 👋\nworld  ");
		assertThat(update.getValue().message().from().id()).isEqualTo(111L);
		assertThat(update.getValue().message().chat().id()).isEqualTo(222L);
	}

	@Test
	void acknowledgesIgnoredUpdatesWith200() throws Exception {
		when(webhookService.handle(any())).thenReturn(WebhookResult.IGNORED_UNAUTHORIZED);

		mockMvc.perform(post(URL).header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET)
						.contentType(MediaType.APPLICATION_JSON).content(TEXT_UPDATE))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsMissingSecret() throws Exception {
		mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(TEXT_UPDATE))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

		verify(webhookService, never()).handle(any());
	}

	@Test
	void rejectsWrongSecret() throws Exception {
		mockMvc.perform(post(URL).header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET + "x")
						.contentType(MediaType.APPLICATION_JSON).content(TEXT_UPDATE))
				.andExpect(status().isUnauthorized());

		verify(webhookService, never()).handle(any());
	}

	/** The same endpoint written with percent-encoded letters must not skip the check. */
	@Test
	void rejectsMissingSecretForEncodedPath() throws Exception {
		mockMvc.perform(post(URI.create("/api/telegram/%77ebhook"))
						.contentType(MediaType.APPLICATION_JSON).content(TEXT_UPDATE))
				.andExpect(status().isUnauthorized());

		verify(webhookService, never()).handle(any());
	}

	@Test
	void checksSecretBeforeReadingBody() throws Exception {
		// Without the secret, even a malformed body gets 401, not a validation error.
		mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsMalformedJsonWithValidSecret() throws Exception {
		mockMvc.perform(post(URL).header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET)
						.contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));

		verify(webhookService, never()).handle(any());
	}

	@Test
	void rejectsUpdateWithoutUpdateId() throws Exception {
		mockMvc.perform(post(URL).header(TelegramWebhookSecretFilter.SECRET_HEADER, SECRET)
						.contentType(MediaType.APPLICATION_JSON).content("{\"message\": null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

		verify(webhookService, never()).handle(any());
	}

}
