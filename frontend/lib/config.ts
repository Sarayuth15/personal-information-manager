/**
 * Public frontend configuration. Only NEXT_PUBLIC_* values are available in
 * the browser; never put secrets here.
 */

const botUsername = process.env.NEXT_PUBLIC_TELEGRAM_BOT_USERNAME?.trim().replace(/^@/, "");

/** Link that opens the Telegram chat with the bot, or null when not configured. */
export const telegramBotUrl: string | null =
  botUsername && /^[A-Za-z0-9_]{5,32}$/.test(botUsername) ? `https://t.me/${botUsername}` : null;

/**
 * Origin of the backend API, without a trailing slash. Set it to an empty
 * string when a reverse proxy serves the API on the same origin as the website.
 */
export const apiBaseUrl: string = (process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8585")
  .trim()
  .replace(/\/+$/, "");
