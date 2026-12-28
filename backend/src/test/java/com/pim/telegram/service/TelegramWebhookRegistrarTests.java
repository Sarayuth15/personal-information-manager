package com.pim.telegram.service;

import com.pim.telegram.config.TelegramProperties;
import com.pim.telegram.dto.SetWebhookRequest;
import com.pim.telegram.dto.TelegramApiResponse;
import com.pim.user.config.OwnerProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith({ MockitoExtension.class, OutputCaptureExtension.class })
class TelegramWebhookRegistrarTests {

	private static final String SECRET = "registrar-secret-0123456789abcdefghij";

	private static final String TOKEN = "123456789:AAF-fake_token";

	private static final String BASE_URL = "https://pim.example.com";

	private static final String WEBHOOK_URL = "https://pim.example.com/api/telegram/webhook";

	@Mock
	private TelegramBotClient botClient;

	@ParameterizedTest
	@ValueSource(strings = { BASE_URL, BASE_URL + "/" })
	void registersWebhookWithConfiguredTokenAndSecret(String baseUrl, CapturedOutput output) {
		when(botClient.setWebhook(any(), any())).thenReturn(new TelegramApiResponse(true, "Webhook was set"));

		registrar(TOKEN, baseUrl, 111L).registerWebhook();

		verify(botClient).setWebhook(TOKEN, new SetWebhookRequest(WEBHOOK_URL, SECRET, List.of("message")));
		assertThat(output).contains("Telegram webhook registered: " + WEBHOOK_URL);
		assertNoSecrets(output);
	}

	@Test
	void namesEveryMissingSetting(CapturedOutput output) {
		registrar("", BASE_URL, null).registerWebhook();

		verifyNoInteractions(botClient);
		assertThat(output).contains("TELEGRAM_BOT_TOKEN is missing", "PIM_OWNER_TELEGRAM_USER_ID is missing");
	}

	@Test
	void reportsMissingSettingsEvenWithoutPublicAddress(CapturedOutput output) {
		registrar(null, null, 111L).registerWebhook();

		verifyNoInteractions(botClient);
		assertThat(output).contains("TELEGRAM_BOT_TOKEN is missing")
				.doesNotContain("PIM_OWNER_TELEGRAM_USER_ID is missing");
	}

	@Test
	void rejectsMalformedTokenWithoutPrintingIt(CapturedOutput output) {
		registrar("not/a token", BASE_URL, 111L).registerWebhook();

		verifyNoInteractions(botClient);
		assertThat(output).contains("TELEGRAM_BOT_TOKEN is not in the format").doesNotContain("not/a token");
	}

	@ParameterizedTest
	@ValueSource(strings = { "http://pim.example.com", "pim.example.com", WEBHOOK_URL })
	void rejectsAddressTelegramCannotUse(String baseUrl, CapturedOutput output) {
		registrar(TOKEN, baseUrl, 111L).registerWebhook();

		verifyNoInteractions(botClient);
		assertThat(output).contains("TELEGRAM_WEBHOOK_BASE_URL must be an address like");
	}

	@Test
	void skipsRegistrationWithoutPublicAddress(CapturedOutput output) {
		registrar(TOKEN, "", 111L).registerWebhook();

		verifyNoInteractions(botClient);
		assertThat(output).contains("TELEGRAM_WEBHOOK_BASE_URL is empty");
		assertNoSecrets(output);
	}

	@Test
	void logsWhyTelegramRefusedWithoutStoppingTheApplication(CapturedOutput output) {
		when(botClient.setWebhook(any(), any())).thenReturn(TelegramApiResponse.failure("Unauthorized"));

		registrar(TOKEN, BASE_URL, 111L).registerWebhook();

		assertThat(output).contains("Telegram webhook not registered for " + WEBHOOK_URL + ": Unauthorized");
		assertNoSecrets(output);
	}

	private static void assertNoSecrets(CapturedOutput output) {
		assertThat(output).doesNotContain(SECRET).doesNotContain(TOKEN);
	}

	private TelegramWebhookRegistrar registrar(String botToken, String baseUrl, Long ownerTelegramId) {
		return new TelegramWebhookRegistrar(new TelegramProperties(SECRET, botToken, baseUrl),
				new OwnerProperties("maya", null, null, ownerTelegramId), botClient);
	}

}
