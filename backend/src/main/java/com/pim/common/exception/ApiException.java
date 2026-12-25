package com.pim.common.exception;

/**
 * Base exception for expected business errors. The message is returned to the
 * client, so it must never contain sensitive data.
 */
public class ApiException extends RuntimeException {

	private final ErrorCode errorCode;

	public ApiException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}

}
