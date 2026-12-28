package com.pim.telegram.service;

import com.pim.telegram.dto.SetWebhookRequest;
import com.pim.telegram.dto.TelegramApiResponse;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;

/**
 * Calls the Telegram Bot API. The bot token is part of every request URL, and
 * client exceptions contain that URL, so they are never logged or rethrown.
 */
@Component
public class TelegramBotClient {

	private static final String API_URL = "https://api.telegram.org/bot";

	private final RestClient restClient;

	public TelegramBotClient(RestClient telegramRestClient) {
		this.restClient = telegramRestClient;
	}

	/** Registers the webhook. Problems are reported in the result, not thrown. */
	public TelegramApiResponse setWebhook(String botToken, SetWebhookRequest request) {
		try {
			TelegramApiResponse response = restClient.post()
					.uri(URI.create(API_URL + botToken + "/setWebhook"))
					.contentType(MediaType.APPLICATION_JSON)
					.body(request)
					.retrieve()
					// Telegram explains errors in the same JSON format, so read the body.
					.onStatus(HttpStatusCode::isError, (httpRequest, httpResponse) -> {
					})
					.body(TelegramApiResponse.class);
			return response != null ? response : TelegramApiResponse.failure("Telegram sent an empty response");
		}
		catch (RestClientException ex) {
			String cause = NestedExceptionUtils.getMostSpecificCause(ex).getClass().getSimpleName();
			return TelegramApiResponse.failure("No valid response from api.telegram.org (" + cause + ")");
		}
	}

}
