package com.pim.telegram.service;

import com.pim.telegram.config.TelegramProperties;
import com.pim.telegram.controller.TelegramWebhookController;
import com.pim.telegram.dto.SetWebhookRequest;
import com.pim.telegram.dto.TelegramApiResponse;
import com.pim.user.config.OwnerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Registers the Telegram webhook on startup from the {@code .env} settings.
 *
 * <p>Runs once the application is ready, not earlier: Telegram may deliver
 * waiting messages immediately, and they would be ignored if the owner account
 * were not linked yet.
 *
 * <p>Problems are logged and never stop the application, so stored messages stay
 * available when Telegram is not. The bot token and webhook secret are never
 * logged.
 */
@Component
@EnableConfigurationProperties(OwnerProperties.class)
public class TelegramWebhookRegistrar {

	private static final Logger log = LoggerFactory.getLogger(TelegramWebhookRegistrar.class);

	private static final Pattern BOT_TOKEN = Pattern.compile("[0-9]+:[A-Za-z0-9_-]+");

	private static final Pattern BASE_URL = Pattern.compile("https://[A-Za-z0-9.-]+(:[0-9]+)?/?");

	private static final List<String> ALLOWED_UPDATES = List.of("message");

	private final TelegramProperties telegramProperties;

	private final OwnerProperties ownerProperties;

	private final TelegramBotClient botClient;

	public TelegramWebhookRegistrar(TelegramProperties telegramProperties, OwnerProperties ownerProperties,
			TelegramBotClient botClient) {
		this.telegramProperties = telegramProperties;
		this.ownerProperties = ownerProperties;
		this.botClient = botClient;
	}

	@EventListener(ApplicationReadyEvent.class)
	public void registerWebhook() {
		List<String> problems = findConfigurationProblems();
		if (!problems.isEmpty()) {
			log.error("Telegram webhook not registered. Fix these settings in backend/.env and restart: {}",
					String.join("; ", problems));
			return;
		}
		if (!StringUtils.hasText(telegramProperties.webhookBaseUrl())) {
			log.warn("Telegram webhook not registered: TELEGRAM_WEBHOOK_BASE_URL is empty."
					+ " Set it to the public HTTPS address of this backend and restart");
			return;
		}

		String url = StringUtils.trimTrailingCharacter(telegramProperties.webhookBaseUrl(), '/')
				+ TelegramWebhookController.WEBHOOK_PATH;
		TelegramApiResponse response = botClient.setWebhook(telegramProperties.botToken(),
				new SetWebhookRequest(url, telegramProperties.webhookSecret(), ALLOWED_UPDATES));
		if (response.ok()) {
			log.info("Telegram webhook registered: {}", url);
		}
		else {
			log.error("Telegram webhook not registered for {}: {}", url, response.description());
		}
	}

	/** The webhook secret is not checked here: the application does not start without a valid one. */
	private List<String> findConfigurationProblems() {
		List<String> problems = new ArrayList<>();
		String botToken = telegramProperties.botToken();
		if (!StringUtils.hasText(botToken)) {
			problems.add("TELEGRAM_BOT_TOKEN is missing");
		}
		else if (!BOT_TOKEN.matcher(botToken).matches()) {
			problems.add("TELEGRAM_BOT_TOKEN is not in the format @BotFather gives (numbers, a colon, then letters and digits)");
		}
		if (ownerProperties.telegramUserId() == null) {
			problems.add("PIM_OWNER_TELEGRAM_USER_ID is missing");
		}
		String baseUrl = telegramProperties.webhookBaseUrl();
		if (StringUtils.hasText(baseUrl) && !BASE_URL.matcher(baseUrl).matches()) {
			problems.add("TELEGRAM_WEBHOOK_BASE_URL must be an address like https://example.com, without a path");
		}
		return problems;
	}

}
