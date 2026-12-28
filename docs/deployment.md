# Deployment

Docker Compose runs the complete application on one server:

```
Internet → proxy (Caddy, ports 80 and 443) ┬ /api/* → backend → MySQL
                                           └ other  → frontend
```

Only the proxy is reachable from outside. The website and the API share one address, and Caddy gets and renews the HTTPS certificate automatically.

## What you need

- A server with Docker Engine and the Compose plugin
- A domain name whose DNS record points to the server
- Ports 80 and 443 open and not used by another program

## 1. Configure

Copy the project to the server, then create the environment file:

```bash
cp .env.example .env
chmod 600 .env
```

| Variable | Value |
|---|---|
| `SITE_URL` | Your public address without a trailing slash, for example `https://pim.example.com` |
| `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` | Two different random values (`openssl rand -hex 24`) |
| `TELEGRAM_WEBHOOK_SECRET` | `openssl rand -hex 32` |
| `TELEGRAM_BOT_TOKEN` | The token from @BotFather (see [telegram.md](telegram.md#1-create-a-bot)) |
| `PIM_OWNER_USERNAME`, `PIM_OWNER_PASSWORD` | Your sign-in; the password needs at least 12 characters |
| `PIM_OWNER_TELEGRAM_USER_ID` | Your Telegram ID (see [telegram.md](telegram.md#2-find-your-telegram-user-id)) |
| `NEXT_PUBLIC_TELEGRAM_BOT_USERNAME` | Optional; enables the "New" buttons |

Use only letters, digits, `-` and `_` in passwords. Set the MySQL passwords before the first start: MySQL reads them only when it creates its data volume.

Compose sets the database host and port, the allowed origin, secure cookies and `TELEGRAM_WEBHOOK_BASE_URL` (from `SITE_URL`) itself, so the values for those in `.env` have no effect here.

## 2. Start

```bash
docker compose up -d --build --wait
docker compose ps
```

All four services should be running; `mysql`, `backend` and `frontend` report `healthy`. Flyway creates the tables on the first start. Open `SITE_URL` and sign in.

## 3. Connect Telegram

The backend registers the webhook with Telegram each time it starts. Check the result:

```bash
docker compose logs backend | grep "Telegram webhook"
```

`Telegram webhook registered: …` means it worked; now send your bot a message. [telegram.md](telegram.md#5-start-the-backend) explains the other results. After correcting `.env`, run `docker compose up -d` again.

A bot has only one webhook. Starting the backend on another computer with the same bot token and its own address moves the messages there.

## Trying it on your own computer

Keep `SITE_URL=http://localhost` and run the same command. Use Chrome, Edge or Firefox: Safari doesn't accept secure cookies from `http://localhost`. Telegram can't deliver to this address, so the backend logs that the webhook wasn't registered. That's expected.

## Updating

Back up first, then get the new code and run:

```bash
docker compose up -d --build --wait
```

New migrations run when the backend starts. Restarting the backend signs everyone out, because sessions are kept in memory. Changing `SITE_URL` or an owner setting needs the same command; changing `deploy/Caddyfile` needs `docker compose restart proxy`.

## Backup and restore

The messages live in the `mysql-data` volume. **`docker compose down -v` deletes it permanently.** Plain `docker compose down` doesn't.

Back up:

```bash
docker compose exec -T mysql sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction "$MYSQL_DATABASE"' > pim-backup.sql
```

Restore. This **replaces** the current tables:

```bash
docker compose stop backend
docker compose exec -T mysql sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$MYSQL_DATABASE"' < pim-backup.sql
docker compose start backend
```

Backups contain your messages in plain text. Store them somewhere private, and not only on the same server. On Windows, run these in Git Bash: PowerShell's `>` can change the file's encoding.

## Troubleshooting

| Problem | What to check |
|---|---|
| A service isn't healthy | `docker compose logs backend` (or `mysql`, `frontend`, `proxy`) |
| No HTTPS certificate | DNS points to the server, ports 80 and 443 are open, then `docker compose logs proxy` |
| Sign-in returns "Invalid CORS request" | `SITE_URL` must match the address in the browser exactly |
| `Access denied` for the database user | The password in `.env` differs from the one used when the volume was created |
| Port already in use | Another program uses port 80 or 443 on this machine |
