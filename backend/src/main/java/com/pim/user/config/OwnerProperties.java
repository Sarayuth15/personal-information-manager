package com.pim.user.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Optional owner account created on startup, bound from {@code pim.owner.*}.
 * Leave {@code username} empty to skip.
 */
@ConfigurationProperties(prefix = "pim.owner")
public record OwnerProperties(String username, String password, String displayName, Long telegramUserId) {

	public boolean isConfigured() {
		return StringUtils.hasText(username);
	}

	@Override
	public String toString() {
		// Never print the password.
		return "OwnerProperties[username=" + username + ", password=****, displayName=" + displayName
				+ ", telegramUserId=" + telegramUserId + "]";
	}

}
