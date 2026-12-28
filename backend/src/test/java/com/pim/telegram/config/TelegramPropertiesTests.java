package com.pim.telegram.config;

import com.pim.user.config.OwnerProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;

/** The application must refuse to start without a strong webhook secret. */
class TelegramPropertiesTests {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
			.withUserConfiguration(Config.class);

	@Test
	void failsWhenSecretMissing() {
		runner.run(context -> assertThat(context).hasFailed());
	}

	/** Spring Boot prints rejected values of constrained properties, so the secret must not be one. */
	@Test
	void failsWhenSecretTooShortWithoutPrintingIt() {
		runner.withPropertyValues("pim.telegram.webhook-secret=my-short-secret").run(context -> {
			assertThat(context).hasFailed();
			StringWriter report = new StringWriter();
			context.getStartupFailure().printStackTrace(new PrintWriter(report));
			assertThat(report.toString()).contains("TELEGRAM_WEBHOOK_SECRET must be set")
					.doesNotContain("my-short-secret");
		});
	}

	@Test
	void failsWhenSecretHasCharactersTelegramRejects() {
		runner.withPropertyValues("pim.telegram.webhook-secret=" + "a".repeat(31) + "!")
				.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void startsWithValidSecretAndNeverPrintsIt() {
		String secret = "A1_b2-" + "c".repeat(40);
		runner.withPropertyValues("pim.telegram.webhook-secret=" + secret).run(context -> {
			assertThat(context).hasNotFailed();
			TelegramProperties properties = context.getBean(TelegramProperties.class);
			assertThat(properties.webhookSecret()).isEqualTo(secret);
			assertThat(properties.toString()).doesNotContain(secret);
		});
	}

	/** Loads the real application.yml, so this also covers the variable names used there. */
	@Test
	void readsTelegramSettingsFromEnvironmentVariables() {
		String secret = "s".repeat(32);
		runner.withInitializer(new ConfigDataApplicationContextInitializer())
				.withPropertyValues("TELEGRAM_WEBHOOK_SECRET=" + secret, "TELEGRAM_BOT_TOKEN=123:fake-token",
						"TELEGRAM_WEBHOOK_BASE_URL=https://pim.example.com", "PIM_OWNER_TELEGRAM_USER_ID=111")
				.run(context -> {
					TelegramProperties properties = context.getBean(TelegramProperties.class);
					assertThat(properties.webhookSecret()).isEqualTo(secret);
					assertThat(properties.botToken()).isEqualTo("123:fake-token");
					assertThat(properties.webhookBaseUrl()).isEqualTo("https://pim.example.com");
					assertThat(properties.toString()).doesNotContain(secret).doesNotContain("fake-token");
					assertThat(context.getBean(OwnerProperties.class).telegramUserId()).isEqualTo(111L);
				});
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties({ TelegramProperties.class, OwnerProperties.class })
	static class Config {
	}

}
