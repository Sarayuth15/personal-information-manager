package com.pim.telegram.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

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

	@Test
	void failsWhenSecretTooShort() {
		runner.withPropertyValues("pim.telegram.webhook-secret=short")
				.run(context -> assertThat(context).hasFailed());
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

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(TelegramProperties.class)
	static class Config {
	}

}
