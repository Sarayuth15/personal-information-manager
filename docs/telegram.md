# Telegram integration

The backend receives messages through a Telegram **webhook**: Telegram sends each update to `POST /api/telegram/webhook` over HTTPS. Text messages from your own Telegram account are stored exactly as sent.

## How an update is processed

1. **Secret token.** Telegram sends the secret you registered in the `X-Telegram-Bot-Api-Secret-Token` header. If it's missing or wrong, the request gets **401** and the body is never read. The comparison is constant-time.
2. **No new message** (edited messages, channel posts, button callbacks): ignored.
3. **Already stored `update_id`** (Telegram re-sends when it doesn't get a 200 in time): ignored. If two copies arrive at the same moment, the database's unique constraints still keep exactly one row.
4. **Sender check.** `from.id` must match the `telegram_user_id` of an enabled user. Bots and anyone else are ignored.
5. **Type.** Only text messages are stored for now. Photos, voice notes, stickers and so on are acknowledged but not stored.
6. **Store.** The text is saved unchanged, with the update, message, chat and sender IDs and the original timestamp.

Steps 2 to 5 still return **200**, so Telegram doesn't keep re-sending updates that were deliberately ignored. Message text is never logged.

## Setup

### 1. Create a bot

In Telegram, talk to [@BotFather](https://t.me/BotFather), send `/newbot`, and keep the **bot token** it gives you. The backend uses it only to register the webhook (step 5). Treat it like a password: anyone who has it controls the bot.

### 2. Find your Telegram user ID

Send any message to [@userinfobot](https://t.me/userinfobot). It replies with your numeric ID.

### 3. Configure `.env`

```properties
# 32-256 characters of A-Z a-z 0-9 _ -   (e.g. openssl rand -hex 32)
TELEGRAM_WEBHOOK_SECRET=<random secret>
TELEGRAM_BOT_TOKEN=<bot token from step 1>

PIM_OWNER_USERNAME=<login name for the web dashboard>
PIM_OWNER_PASSWORD=<at least 12 characters, at most 72 bytes>
PIM_OWNER_DISPLAY_NAME=<optional, shown in the greeting>
PIM_OWNER_TELEGRAM_USER_ID=<your ID from step 2>
```

On startup the backend creates the owner account if it doesn't exist. You also use this username and password to sign in to the web dashboard. The password is stored only as a BCrypt hash. If the account already exists, the password is **not** changed, but the display name and Telegram ID are updated from `.env`. Clearing `PIM_OWNER_TELEGRAM_USER_ID` unlinks Telegram, and messages then stop being stored.

### 4. Make the backend reachable over HTTPS

Telegram can only deliver to a public HTTPS URL, on port 443, 80, 88 or 8443. For local development, use a tunnel to your backend port (8585). For example:

```bash
cloudflared tunnel --url http://localhost:8585
# or
ngrok http 8585
```

Each tool prints a public `https://…` URL. Add it to `.env`, without a path:

```properties
TELEGRAM_WEBHOOK_BASE_URL=https://<public-host>
```

### 5. Start the backend

Restart the backend with the tunnel running. Once it's ready, it registers `<TELEGRAM_WEBHOOK_BASE_URL>/api/telegram/webhook` with Telegram, using the bot token and webhook secret from `.env`. The result is in the log:

| Log message | Meaning |
|---|---|
| `Telegram webhook registered: …` | Done |
| `Telegram webhook not registered. Fix these settings …` | Lists every missing or invalid setting |
| `Telegram webhook not registered: TELEGRAM_WEBHOOK_BASE_URL is empty` | Set the address from step 4 |
| `Telegram webhook not registered for …` | Telegram refused or couldn't be reached. The reason follows, e.g. `Unauthorized` for a wrong bot token. |

None of these stop the backend, so stored messages stay available. Only a missing or invalid `TELEGRAM_WEBHOOK_SECRET` does. The bot token and secret are never logged.

Free tunnel URLs change each time the tunnel restarts. When that happens, update `TELEGRAM_WEBHOOK_BASE_URL` and restart the backend. Telegram keeps undelivered messages for up to 24 hours and sends them after the webhook is registered again.

### 6. Try it

Send your bot a text message, then check the database:

```sql
SELECT id, message_type, raw_text, message_date FROM telegram_messages ORDER BY id DESC LIMIT 5;
```

## Known limitation: switching to a different bot

Keep using the same bot once you have stored messages. Telegram numbers messages separately for each bot, starting again from 1, while your chat ID stays the same. A new bot's messages can therefore look like ones that are already stored, and those are **not saved**. The backend logs a warning (`Update … was not stored`) each time. Getting a new token for the same bot is fine.

## Testing without Telegram

You can send an update directly to a local backend. The secret has to match your `.env`.

```bash
curl -X POST http://localhost:8585/api/telegram/webhook \
  -H "Content-Type: application/json" \
  -H "X-Telegram-Bot-Api-Secret-Token: <TELEGRAM_WEBHOOK_SECRET>" \
  -d '{"update_id":1,"message":{"message_id":1,"from":{"id":<YOUR_TELEGRAM_ID>,"is_bot":false},"chat":{"id":<YOUR_TELEGRAM_ID>,"type":"private"},"date":1768705445,"text":"hello"}}'
```
