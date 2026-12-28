package com.pim.telegram.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Body of Telegram's
 * <a href="https://core.telegram.org/bots/api#setwebhook">setWebhook</a> method.
 */
public record SetWebhookRequest(
		@JsonProperty("url") String url,
		@JsonProperty("secret_token") String secretToken,
		@JsonProperty("allowed_updates") List<String> allowedUpdates) {

	@Override
	public String toString() {
		// Never print the secret; Spring logs request bodies at debug level.
		return "SetWebhookRequest[url=" + url + ", secretToken=****, allowedUpdates=" + allowedUpdates + "]";
	}

}
