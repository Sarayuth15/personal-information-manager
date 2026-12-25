package com.pim.auth.service;

import com.pim.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Loads sign-in accounts from the {@code users} table. */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	public DatabaseUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String username) {
		return userRepository.findByUsername(username)
				// The database also matches accents and invisible characters ("máya" finds
				// "maya"). Each spelling would get its own failed-attempt counter in
				// LoginAttemptService, so only upper and lower case may differ, as there.
				.filter(user -> user.getUsername().toLowerCase(Locale.ROOT).equals(username.toLowerCase(Locale.ROOT)))
				.map(AuthenticatedUser::from)
				// Never shown to clients: Spring Security converts this into a
				// generic bad-credentials failure.
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

}
