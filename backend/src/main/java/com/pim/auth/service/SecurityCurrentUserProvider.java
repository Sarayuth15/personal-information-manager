package com.pim.auth.service;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import com.pim.user.service.CurrentUserProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** The current user is the one signed in to this request's session. */
@Component
public class SecurityCurrentUserProvider implements CurrentUserProvider {

	@Override
	public Long currentUserId() {
		return currentUser().getId();
	}

	/** @throws ApiException {@code UNAUTHORIZED} when the request is not signed in */
	public AuthenticatedUser currentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
			return user;
		}
		throw new ApiException(ErrorCode.UNAUTHORIZED, "Not signed in");
	}

}
