package com.pim.telegram.service;

import com.pim.telegram.dto.SetWebhookRequest;
import com.pim.telegram.dto.TelegramApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Uses a mock server; nothing is sent to Telegram. */
class TelegramBotClientTests {

	private static final String TOKEN = "123456789:AAF-fake_token";

	private static final String SET_WEBHOOK_URL = "https://api.telegram.org/bot" + TOKEN + "/setWebhook";

	private static final SetWebhookRequest REQUEST = new SetWebhookRequest(
			"https://pim.example.com/api/telegram/webhook", "client-secret", List.of("message"));

	private final RestClient.Builder builder = RestClient.builder();

	private final MockRestServiceServer telegram = MockRestServiceServer.bindTo(builder).build();

	private final TelegramBotClient client = new TelegramBotClient(builder.build());

	@Test
	void sendsAddressSecretAndUpdateTypes() {
		telegram.expect(requestTo(SET_WEBHOOK_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("""
						{
						  "url": "https://pim.example.com/api/telegram/webhook",
						  "secret_token": "client-secret",
						  "allowed_updates": ["message"]
						}
						"""))
				.andRespond(withSuccess("""
						{"ok": true, "result": true, "description": "Webhook was set"}
						""", MediaType.APPLICATION_JSON));

		TelegramApiResponse response = client.setWebhook(TOKEN, REQUEST);

		assertThat(response).isEqualTo(new TelegramApiResponse(true, "Webhook was set"));
		telegram.verify();
	}

	@Test
	void returnsTelegramsExplanationForErrors() {
		telegram.expect(requestTo(SET_WEBHOOK_URL))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
						.body("""
								{"ok": false, "error_code": 401, "description": "Unauthorized"}
								"""));

		assertThat(client.setWebhook(TOKEN, REQUEST)).isEqualTo(TelegramApiResponse.failure("Unauthorized"));
	}

	/** Spring's exception message contains the request URL, and so the token. */
	@Test
	void connectionFailureDoesNotRevealToken() {
		telegram.expect(requestTo(SET_WEBHOOK_URL)).andRespond(withException(new IOException("connection reset")));

		TelegramApiResponse response = client.setWebhook(TOKEN, REQUEST);

		assertThat(response.ok()).isFalse();
		assertThat(response.description()).contains("api.telegram.org", "IOException").doesNotContain(TOKEN);
	}

	@Test
	void unreadableResponseIsReportedAsFailure() {
		telegram.expect(requestTo(SET_WEBHOOK_URL))
				.andRespond(withStatus(HttpStatus.BAD_GATEWAY).contentType(MediaType.TEXT_HTML).body("<html></html>"));

		TelegramApiResponse response = client.setWebhook(TOKEN, REQUEST);

		assertThat(response.ok()).isFalse();
		assertThat(response.description()).doesNotContain(TOKEN);
	}

	@Test
	void requestNeverPrintsSecret() {
		assertThat(REQUEST.toString()).doesNotContain("client-secret");
	}

}
