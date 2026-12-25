package com.pim.telegram.service;

/** What happened to a webhook update. All outcomes are acknowledged to Telegram with HTTP 200. */
public enum WebhookResult {

	/** A new message was stored. */
	STORED,

	/** This update ID was already stored; nothing changed. */
	DUPLICATE,

	/** The update has no new message (e.g. edited message, channel post). */
	IGNORED_NO_MESSAGE,

	/** The sender is a bot, or is not linked to an enabled user. */
	IGNORED_UNAUTHORIZED,

	/** The message type is not stored yet (only text is). */
	IGNORED_UNSUPPORTED_TYPE

}
