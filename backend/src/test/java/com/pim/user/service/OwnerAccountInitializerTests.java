package com.pim.user.service;

import com.pim.user.config.OwnerProperties;
import com.pim.user.entity.User;
import com.pim.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OwnerAccountInitializerTests {

	private static final String PASSWORD = "correct-horse-battery";

	@Mock
	private UserRepository userRepository;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@Test
	void doesNothingWhenNotConfigured() {
		initializer(new OwnerProperties("", null, null, null)).run(null);

		verifyNoInteractions(userRepository);
	}

	@Test
	void createsOwnerWithHashedPassword() {
		when(userRepository.findByUsername("maya")).thenReturn(Optional.empty());

		initializer(new OwnerProperties(" maya ", PASSWORD, "Maya", 111L)).run(null);

		ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(saved.capture());
		User user = saved.getValue();
		assertThat(user.getUsername()).isEqualTo("maya");
		assertThat(user.getDisplayName()).isEqualTo("Maya");
		assertThat(user.getTelegramUserId()).isEqualTo(111L);
		assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2");
		assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
	}

	@Test
	void refusesShortPassword() {
		when(userRepository.findByUsername("maya")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> initializer(new OwnerProperties("maya", "short", null, 111L)).run(null))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PIM_OWNER_PASSWORD")
				.hasMessageNotContaining("short");
		verify(userRepository, never()).save(any());
	}

	/** BCrypt only uses the first 72 bytes; here 30 characters are 90 bytes. */
	@Test
	void refusesPasswordTooLongForBcrypt() {
		when(userRepository.findByUsername("maya")).thenReturn(Optional.empty());
		String password = "\ube44".repeat(30);

		assertThatThrownBy(() -> initializer(new OwnerProperties("maya", password, null, 111L)).run(null))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PIM_OWNER_PASSWORD")
				.hasMessageNotContaining(password);
		verify(userRepository, never()).save(any());
	}

	@Test
	void syncsTelegramIdButKeepsPasswordOfExistingOwner() {
		User existing = new User("maya", "$2a$existing-hash");
		existing.setTelegramUserId(111L);
		when(userRepository.findByUsername("maya")).thenReturn(Optional.of(existing));

		initializer(new OwnerProperties("maya", "a-different-password", "Maya K", 222L)).run(null);

		assertThat(existing.getTelegramUserId()).isEqualTo(222L);
		assertThat(existing.getDisplayName()).isEqualTo("Maya K");
		assertThat(existing.getPasswordHash()).isEqualTo("$2a$existing-hash");
		verify(userRepository, never()).save(any());
	}

	@Test
	void existingOwnerDoesNotNeedPassword() {
		when(userRepository.findByUsername("maya")).thenReturn(Optional.of(new User("maya", "$2a$hash")));

		initializer(new OwnerProperties("maya", "", null, 111L)).run(null);
	}

	private OwnerAccountInitializer initializer(OwnerProperties properties) {
		return new OwnerAccountInitializer(properties, userRepository, passwordEncoder);
	}

}
