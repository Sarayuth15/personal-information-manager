package com.pim.user.service;

/**
 * Resolves the user the current request acts for. Controllers pass the
 * returned ID to services, which always scope data to it.
 */
public interface CurrentUserProvider {

	/**
	 * @return ID of the current user
	 * @throws com.pim.common.exception.ApiException with {@code UNAUTHORIZED}
	 *         when there is no current user
	 */
	Long currentUserId();

}
