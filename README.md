# Personal Information Manager (PIM)

Receives messages from a Telegram bot, stores the original text in MySQL, and shows the messages in a web dashboard.

```
Telegram user → Telegram bot → Spring Boot webhook → MySQL → REST API → Next.js website
```

Messages are stored exactly as they arrive. Nothing is categorised, summarised, translated or rewritten.

> **Status:** Phase 10 (Docker and deployment). See `CLAUDE.md` §12.
>
> Documentation: [architecture](docs/architecture.md), [database](docs/database.md), [API](docs/api.md), [Telegram setup](docs/telegram.md), [deployment](docs/deployment.md).

## Repository layout

| Path | Contents |
|---|---|
| `backend/` | Spring Boot 4.1 (Java 21, Maven), package `com.pim` |
| `frontend/` | Next.js 16 App Router, React 19, TypeScript, Tailwind CSS 4, shadcn/ui, Lucide |
| `docs/ui-reference/` | UI designs. These are the source of truth for the frontend. |
| `docker-compose.yml`, `deploy/` | The complete application in Docker, behind a Caddy reverse proxy. See [deployment](docs/deployment.md). |
| `docker-compose.dev.yml` | Optional: runs only MySQL in Docker for local development |
| `.env.example` | Environment variables template |

## Prerequisites

- **JDK 21.** Set `JAVA_HOME` to it. `./mvnw` uses `JAVA_HOME`, not whichever `java` is first on your PATH.
- **Node.js 24** and npm 11
- **A MySQL 8 server** you can reach from this machine. Docker isn't required, but [can run it for you](docs/database.md#using-docker-instead).

## Local development

### 1. Environment

```bash
cp .env.example .env    # then replace every placeholder value
```

`backend/.env` works too (template: `backend/.env.example`). Both are git-ignored. Never commit them.

### 2. Database

On your MySQL server, create the application database, a separate test database, and a user that can access both. See [docs/database.md](docs/database.md#setting-up-mysql) for the SQL. Then set the `MYSQL_*` values in `.env`.

If MySQL runs on another machine, set `MYSQL_SSL_MODE=REQUIRED` so the connection is encrypted.

### 3. Backend (http://localhost:8585)

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
./mvnw test
```

- On startup the backend reads the root `.env`, connects to MySQL and applies any pending Flyway migrations. It won't start if MySQL is unreachable.
- `./mvnw test` uses the **test database** (`MYSQL_TEST_DATABASE`), never `MYSQL_DATABASE`. Repository tests roll back after each test.

Health check: `GET http://localhost:8585/actuator/health` returns `{"status":"UP"}`.

### 4. Frontend (http://localhost:3000)

```bash
cd frontend
npm install
cp .env.example .env.local   # optional: bot username, API address
npm run dev                  # if port 3000 is taken, Next.js picks another one
```

| Page | What it shows |
|---|---|
| `/` | Dashboard: message list column, greeting, latest and recent messages, stats and 30-day activity |
| `/messages/[id]` | Message list plus the full original message, its Telegram IDs, Copy and Delete |
| `/settings`, `/settings/telegram`, `/settings/security` | Account, Telegram and session info |
| `/login` | Sign-in |

Start the backend first, then sign in with `PIM_OWNER_USERNAME` and `PIM_OWNER_PASSWORD`. New Telegram messages appear when you load the page or come back to it from another tab or window.

- **Use `localhost`, not `127.0.0.1`,** for the website. The sign-in cookies only work when the website and the API share a host name.
- **Different port?** If Next.js picks a port other than 3000, add that address to `CORS_ALLOWED_ORIGINS` and restart the backend. Otherwise the website reports that it can't reach the server.

| Script | Purpose |
|---|---|
| `npm run dev` | Development server |
| `npm run build` / `npm start` | Production build and serve |
| `npm run lint` | ESLint |
| `npm run typecheck` | TypeScript check (no emit) |
| `npm test` | Vitest and React Testing Library (single run). Runs through `scripts/vitest.mjs`, which avoids a Windows drive-letter issue. |
| `npm run test:watch` | Vitest in watch mode |

## Environment variables

| Variable | Used by | Description |
|---|---|---|
| `MYSQL_HOST` | backend | MySQL host (default `localhost`) |
| `MYSQL_PORT` | backend | MySQL port (default `3306`) |
| `MYSQL_DATABASE` | backend | Application database |
| `MYSQL_TEST_DATABASE` | backend tests | Database used only by `./mvnw test` (default `pim_test`) |
| `MYSQL_USER` / `MYSQL_PASSWORD` | backend | Database user |
| `MYSQL_SSL_MODE` | backend | Connection encryption (default `PREFERRED`; use `REQUIRED` for a remote server) |
| `SERVER_PORT` | backend | HTTP port (default `8585`) |
| `TELEGRAM_WEBHOOK_SECRET` | backend | **Required.** Webhook secret token, 32-256 characters of `A-Z a-z 0-9 _ -` |
| `TELEGRAM_BOT_TOKEN` | backend | Bot token from @BotFather, used to register the webhook on startup |
| `TELEGRAM_WEBHOOK_BASE_URL` | backend | Public HTTPS address of the backend, without a path. When set, the webhook is registered on every start. |
| `PIM_OWNER_USERNAME` / `PIM_OWNER_PASSWORD` | backend | Your sign-in for the web dashboard, created on startup (password at least 12 characters and at most 72 bytes, stored as a BCrypt hash) |
| `CORS_ALLOWED_ORIGINS` | backend | Browser origins allowed to call the API (default `http://localhost:3000`) |
| `SESSION_TIMEOUT` | backend | Idle session lifetime (default `12h`) |
| `SESSION_COOKIE_SECURE` | backend | `true` when served over HTTPS (default `false`) |
| `PIM_OWNER_DISPLAY_NAME` | backend | Optional display name |
| `PIM_OWNER_TELEGRAM_USER_ID` | backend | Your Telegram user ID. Only messages from this account are stored. |
| `MYSQL_ROOT_PASSWORD` | Docker only | MySQL administrator password |
| `SITE_URL` | Docker only | Public address of the site (default `http://localhost`). With `https://`, the certificate is automatic. |
| `NEXT_PUBLIC_API_BASE_URL` | frontend (`frontend/.env.local`) | Backend address (default `http://localhost:8585`). Leave it empty when a reverse proxy serves the API and the website from the same address. Read at build time. |
| `NEXT_PUBLIC_TELEGRAM_BOT_USERNAME` | frontend (`frontend/.env.local`; root `.env` with Docker) | Optional. Your bot's username, so the "New" buttons open the Telegram chat. |

See [docs/telegram.md](docs/telegram.md) for bot and webhook setup.
