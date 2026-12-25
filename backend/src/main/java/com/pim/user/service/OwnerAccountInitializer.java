package com.pim.user.service;

import com.pim.user.config.OwnerProperties;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;

/**
 * Creates the owner account from {@code PIM_OWNER_*} settings on startup, so
 * the Telegram webhook has a user to authorise and store messages for.
 *
 * <ul>
 * <li>Not configured: does nothing.</li>
 * <li>User does not exist: creates it with a BCrypt-hashed password.</li>
 * <li>User exists: keeps its password and only syncs the display name and
 * linked Telegram user ID from the settings.</li>
 * </ul>
 */
@Component
@EnableConfigurationProperties(OwnerProperties.class)
public class OwnerAccountInitializer implements ApplicationRunner {

	static final int MIN_PASSWORD_LENGTH = 12;

	/** BCrypt cannot hash more. */
	static final int MAX_PASSWORD_BYTES = 72;

	private static final Logger log = LoggerFactory.getLogger(OwnerAccountInitializer.class);

	private final OwnerProperties properties;

	private final UserRepository userRepository;

	private final PasswordEncoder passwordEncoder;

	public OwnerAccountInitializer(OwnerProperties properties, UserRepository userRepository,
			PasswordEncoder passwordEncoder) {
		this.properties = properties;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!properties.isConfigured()) {
			log.info("No owner account configured (PIM_OWNER_USERNAME is empty); skipping");
			return;
		}

		String username = properties.username().trim();
		Optional<User> existing = userRepository.findByUsername(username);
		if (existing.isPresent()) {
			syncExisting(existing.get());
		}
		else {
			create(username);
		}
	}

	private void create(String username) {
		String password = properties.password();
		if (!StringUtils.hasText(password) || password.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"PIM_OWNER_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters to create the owner account");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new IllegalStateException("PIM_OWNER_PASSWORD must be at most " + MAX_PASSWORD_BYTES
					+ " bytes (72 plain letters and digits; fewer with accents, Korean or emoji)");
		}
		User user = new User(username, passwordEncoder.encode(password));
		user.setDisplayName(blankToNull(properties.displayName()));
		user.setTelegramUserId(properties.telegramUserId());
		userRepository.save(user);
		log.info("Created owner account '{}' (Telegram linked: {})", username, user.getTelegramUserId() != null);
	}

	private void syncExisting(User user) {
		boolean changed = false;
		if (!Objects.equals(user.getTelegramUserId(), properties.telegramUserId())) {
			user.setTelegramUserId(properties.telegramUserId());
			changed = true;
		}
		String displayName = blankToNull(properties.displayName());
		if (displayName != null && !displayName.equals(user.getDisplayName())) {
			user.setDisplayName(displayName);
			changed = true;
		}
		if (changed) {
			log.info("Updated owner account '{}' (Telegram linked: {})", user.getUsername(),
					user.getTelegramUserId() != null);
		}
	}

	private static String blankToNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}

}
