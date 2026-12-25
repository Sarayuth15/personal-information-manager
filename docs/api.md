# API

REST API served by the Spring Boot backend. Endpoints are documented here as each phase adds them.

## Response format

Every endpoint returns the same envelope (`com.pim.common.response.ApiResponse`).

**Success:**

```json
{
  "success": true,
  "data": { },
  "timestamp": "2026-11-11T08:30:00.123Z"
}
```

**Failure:**

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_FAILED",
    "message": "Request validation failed",
    "details": [
      { "field": "size", "message": "must be less than or equal to 100" }
    ]
  },
  "timestamp": "2026-11-11T08:30:00.123Z"
}
```

- `data` is left out on failure, and `error` is left out on success.
- `details` only appears for validation errors. It names each invalid field but **never** includes the value that was sent.
- Timestamps are ISO-8601 in UTC.

## Paginated responses

List endpoints return a `PageResponse` inside `data`. `page` is zero-based.

```json
{
  "content": [ ],
  "page": 0,
  "size": 20,
  "totalElements": 135,
  "totalPages": 7,
  "first": true,
  "last": false
}
```

## Error codes

| `error.code` | HTTP | When |
|---|---|---|
| `VALIDATION_FAILED` | 400 | Invalid body field, query parameter or path variable, or a required parameter is missing |
| `MALFORMED_REQUEST` | 400 | Body is missing or isn't valid JSON |
| `UNAUTHORIZED` | 401 | Not signed in, wrong username or password, or bad webhook secret |
| `FORBIDDEN` | 403 | CSRF token missing or invalid (message `Missing or invalid CSRF token`), or access denied |
| `RESOURCE_NOT_FOUND` | 404 | Unknown path, or a resource that doesn't exist or belongs to another user. Both cases give the same response so other users' data can't be detected. |
| `METHOD_NOT_ALLOWED` | 405 | Wrong HTTP method for the path |
| `CONFLICT` | 409 | Request conflicts with existing data |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Wrong `Content-Type` (send `application/json`) |
| `TOO_MANY_REQUESTS` | 429 | Too many failed sign-ins (see [Sign-in](#post-apiauthlogin)) |
| `INTERNAL_ERROR` | 500 | Unexpected server error. Details are logged on the server only. |

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/actuator/health` | None | Health check: `{"status":"UP"}`. Not wrapped in the envelope, because Spring Actuator produces this response. |
| `POST` | `/api/telegram/webhook` | `X-Telegram-Bot-Api-Secret-Token` header | Receives Telegram updates. See [telegram.md](telegram.md). |
| `GET` | `/api/auth/csrf` | None | Issues the `XSRF-TOKEN` cookie |
| `POST` | `/api/auth/login` | None (CSRF required) | Sign in |
| `GET` | `/api/auth/me` | Session | The signed-in user |
| `POST` | `/api/auth/logout` | CSRF | Sign out |
| `GET` | `/api/messages` | Session | List, search, filter, sort and page through messages |
| `GET` | `/api/messages/{id}` | Session | One message with its Telegram IDs |
| `DELETE` | `/api/messages/{id}` | Session + CSRF | Delete a message |
| `GET` | `/api/dashboard/stats` | Session | Counts, recent messages and daily activity |

All message access is scoped to the signed-in user. Another user's message behaves exactly like one that doesn't exist (`404`).

## Authentication

The API uses a **server-side session** (Spring Security). Sign-in sets the `PIM_SESSION` cookie: `HttpOnly`, `SameSite=Lax`, and `Secure` when `SESSION_COOKIE_SECURE=true`. Every endpoint except health, the webhook, `/api/auth/csrf` and `/api/auth/login` returns `401 UNAUTHORIZED` without a valid session. Sessions expire after `SESSION_TIMEOUT` of inactivity (default 12 hours), and they're held in memory, so restarting the backend signs everyone out.

### CSRF protection

Every `POST`, `PUT`, `PATCH` and `DELETE` (including sign-in and sign-out) must send the CSRF token. Without it, the response is `403 FORBIDDEN` with `Missing or invalid CSRF token`. The Telegram webhook is exempt, because it's protected by its secret token.

1. Call `GET /api/auth/csrf` once. The response sets a readable `XSRF-TOKEN` cookie.
2. On each state-changing request, copy that cookie's value into the `X-XSRF-TOKEN` header.
3. Sign-in replaces the token. Read the cookie again after signing in.

### CORS

Only the origins in `CORS_ALLOWED_ORIGINS` (default `http://localhost:3000`) may call `/api/**` from a browser, with credentials. Allowed methods are `GET`, `POST`, `DELETE` and `OPTIONS`, and allowed headers are `Content-Type` and `X-XSRF-TOKEN`.

### `POST /api/auth/login`

```json
{ "username": "maya", "password": "..." }
```

`username` can be up to 50 characters and `password` up to 128. On success it returns `200` with the user (below) and starts the session.

| Response | When |
|---|---|
| `401 UNAUTHORIZED` `Invalid username or password` | Wrong password, unknown username or disabled account. All three give the same response, so it doesn't reveal which usernames exist. |
| `429 TOO_MANY_REQUESTS` | 5 failed sign-ins for the same username from the same IP within 15 minutes. Sign-in is then blocked for 15 minutes, even with the right password. |
| `403 FORBIDDEN` | CSRF token missing |
| `500 INTERNAL_ERROR` | The password couldn't be checked, e.g. because the database is down. Doesn't count as a failed sign-in. |

The username ignores upper and lower case, but accents and other characters must match exactly.

### `GET /api/auth/me`

```json
{ "id": 1, "username": "maya", "displayName": "Maya" }
```

### `POST /api/auth/logout`

Ends the session and deletes the session cookie. Returns `204 No Content`.

### `GET /api/messages`

| Parameter | Default | Rules |
|---|---|---|
| `q` | none | Search text, up to 200 characters. Matches anywhere in the message, ignoring case and accents (`cafe` finds `Café`). `%` and `_` are matched literally. |
| `from` | none | ISO-8601 instant, **inclusive**, e.g. `2026-01-18T00:00:00Z` or `2026-01-18T00:00:00+07:00` |
| `to` | none | ISO-8601 instant, **exclusive**. Must be after `from`. |
| `sort` | `newest` | `newest` or `oldest`, by Telegram send time |
| `page` | `0` | Zero-based |
| `size` | `20` | 1 to 100 |

To filter by calendar day, send the start of the day in your time zone as `from` and the start of the next day as `to`.

`data` is a [page](#paginated-responses) of:

```json
{
  "id": 42,
  "text": "Original text, exactly as received",
  "messageType": "TEXT",
  "messageDate": "2026-01-18T03:04:05Z",
  "createdAt": "2026-01-18T03:04:06.120Z"
}
```

`text` is the stored original and is never shortened or changed. `messageDate` is when it was sent on Telegram, and `createdAt` is when it was stored.

### `GET /api/messages/{id}`

Same fields as a list item, plus `telegramMessageId`, `telegramChatId`, `telegramUpdateId` and `telegramUserId`. Returns `404` if the message doesn't exist or belongs to another user.

### `DELETE /api/messages/{id}`

Returns `204 No Content` with an empty body, or `404` as above. Deleting can't be undone.

### `GET /api/dashboard/stats`

| Parameter | Default | Rules |
|---|---|---|
| `tz` | `UTC` | IANA time zone, e.g. `Asia/Bangkok`. Used for the today, week and month boundaries. |

```json
{
  "timeZone": "Asia/Bangkok",
  "totalMessages": 135,
  "todayMessages": 4,
  "weekMessages": 17,
  "monthMessages": 52,
  "recentMessages": [ { "id": 42, "text": "...", "messageType": "TEXT", "messageDate": "...", "createdAt": "..." } ],
  "activity": [ { "date": "2025-12-24", "count": 0 }, { "date": "2025-12-25", "count": 3 } ]
}
```

- **Week:** starts on Monday.
- **`recentMessages`:** the 5 newest messages.
- **`activity`:** always exactly 30 days, oldest first, ending today in `tz`. Days without messages are included with a count of `0`.

### `POST /api/telegram/webhook`

Called by Telegram, not by the frontend. The body is a Telegram [Update](https://core.telegram.org/bots/api#update) in JSON.

| Response | When |
|---|---|
| `200` `{"success":true,...}` | Update accepted. This includes updates that were deliberately ignored: duplicates, unauthorised senders, non-text messages, and updates without a new message. |
| `401 UNAUTHORIZED` | Secret header missing or wrong. Checked before the body is read. |
| `400 MALFORMED_REQUEST` / `VALIDATION_FAILED` | Body isn't valid JSON, or required fields such as `update_id` are missing |
| `415 UNSUPPORTED_MEDIA_TYPE` | `Content-Type` isn't `application/json` |
