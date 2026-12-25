package com.pim.telegram.controller;

import com.pim.common.response.ApiResponse;
import com.pim.telegram.dto.TelegramUpdate;
import com.pim.telegram.service.TelegramWebhookService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Receives updates from Telegram. The secret token is verified by
 * {@link TelegramWebhookSecretFilter} before this controller runs.
 *
 * <p>Every accepted update is answered with 200, including ones that are
 * deliberately ignored, so Telegram does not retry them.
 */
@RestController
public class TelegramWebhookController {

	public static final String WEBHOOK_PATH = "/api/telegram/webhook";

	private final TelegramWebhookService webhookService;

	public TelegramWebhookController(TelegramWebhookService webhookService) {
		this.webhookService = webhookService;
	}

	@PostMapping(path = WEBHOOK_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<Void> receive(@Valid @RequestBody TelegramUpdate update) {
		webhookService.handle(update);
		return ApiResponse.success(null);
	}

}
