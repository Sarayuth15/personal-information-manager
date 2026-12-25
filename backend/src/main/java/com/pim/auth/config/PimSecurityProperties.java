package com.pim.auth.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Security settings, bound from {@code pim.security.*}.
 *
 * @param allowedOrigins   exact browser origins allowed by CORS, e.g.
 *                         {@code http://localhost:3000}. Wildcards are not
 *                         allowed because requests carry credentials.
 * @param maxLoginFailures failed sign-ins per username and IP before lockout
 * @param loginLockout     how long sign-in stays blocked after too many failures
 */
@Validated
@ConfigurationProperties(prefix = "pim.security")
public record PimSecurityProperties(
		@NotEmpty List<@Pattern(regexp = "https?://[^*\\s/]+", message = "must be an exact origin like http://localhost:3000") String> allowedOrigins,
		@Min(1) @Max(100) int maxLoginFailures,
		@NotNull Duration loginLockout) {
}
