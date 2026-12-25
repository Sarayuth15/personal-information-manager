package com.pim.auth.service;

import com.pim.user.entity.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

/**
 * The signed-in user, stored in the HTTP session. Holds the password hash only
 * until authentication completes; Spring Security then erases it.
 */
public final class AuthenticatedUser implements UserDetails, CredentialsContainer {

	@Serial
	private static final long serialVersionUID = 1L;

	private static final List<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

	private final Long id;

	private final String username;

	private final String displayName;

	private final boolean enabled;

	private String passwordHash;

	AuthenticatedUser(Long id, String username, String displayName, boolean enabled, String passwordHash) {
		this.id = id;
		this.username = username;
		this.displayName = displayName;
		this.enabled = enabled;
		this.passwordHash = passwordHash;
	}

	public static AuthenticatedUser from(User user) {
		return new AuthenticatedUser(user.getId(), user.getUsername(), user.getDisplayName(), user.isEnabled(),
				user.getPasswordHash());
	}

	public Long getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	@Override
	public String getUsername() {
		return username;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public boolean isEnabled() {
		return enabled;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return AUTHORITIES;
	}

	@Override
	public void eraseCredentials() {
		passwordHash = null;
	}

	@Override
	public String toString() {
		return "AuthenticatedUser[id=" + id + ", username=" + username + "]";
	}

}
