package com.pim.auth.dto;

import com.pim.auth.service.AuthenticatedUser;

/** The signed-in user, as returned by login and {@code GET /api/auth/me}. */
public record CurrentUserResponse(Long id, String username, String displayName) {

	public static CurrentUserResponse from(AuthenticatedUser user) {
		return new CurrentUserResponse(user.getId(), user.getUsername(), user.getDisplayName());
	}

}
