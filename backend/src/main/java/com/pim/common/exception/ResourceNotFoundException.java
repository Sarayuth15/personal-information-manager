package com.pim.common.exception;

/**
 * Thrown when a requested resource does not exist or is not visible to the
 * current user. Both cases return the same response so that the existence of
 * another user's data is not revealed.
 */
public class ResourceNotFoundException extends ApiException {

	public ResourceNotFoundException(String resourceName) {
		super(ErrorCode.RESOURCE_NOT_FOUND, resourceName + " not found");
	}

}
