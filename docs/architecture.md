# Architecture

```
Telegram user → Telegram bot → Spring Boot webhook → MySQL → REST API → Next.js website
```

## Backend (`backend/`, package `com.pim`)

The code is organised by feature. Each feature package holds its own `controller`, `service`, `repository`, `entity` and `dto` sub-packages, and only the ones it needs.

| Package | Responsibility | Status |
|---|---|---|
| `common.response` | `ApiResponse` envelope, `ApiError`, `PageResponse` | Phase 3 |
| `common.exception` | `ErrorCode`, `ApiException`, `ResourceNotFoundException`, `GlobalExceptionHandler` | Phase 3 |
| `user` | `User` entity and repository, BCrypt `PasswordEncoder`, owner account created from `.env` at startup, `CurrentUserProvider` interface | Phases 2 and 4 |
| `message` | `TelegramMessage` entity and repository; list, search, filter, sort, detail and delete APIs (`MessageService`, `MessageSpecifications`) | Phases 2 and 5 |
| `telegram` | Webhook controller, secret-token filter, update DTOs, `TelegramWebhookService` (authorisation, duplicate handling, storage), `TelegramWebhookRegistrar` (registers the webhook on startup through `TelegramBotClient`). See [telegram.md](telegram.md). | Phase 4 |
| `common.config`, `common.web` | `Clock` bean; `JsonErrorWriter` for errors raised in filters | Phases 5 and 6 |
| `auth` | `SecurityConfig` (rules, sessions, CSRF, CORS, security headers), `AuthenticationConfig` (BCrypt via `DaoAuthenticationProvider`), `AuthController`, `AuthService`, `LoginAttemptService`, `SecurityCurrentUserProvider` | Phase 6 |
| `dashboard` | Statistics endpoint (`DashboardService`); time-zone-aware day, week and month counts, 30-day activity | Phase 5 |

### What each layer does

- **Controller:** maps HTTP to service calls, validates input with `@Valid` and constraint annotations, and returns `ApiResponse`. No business logic.
- **Service:** business logic and transactions. Throws `ApiException` subclasses for expected errors.
- **Repository:** Spring Data JPA, database access only.
- **Entity:** JPA mapping of the Flyway-managed tables. Never returned from the API.
- **DTO:** Java records for request and response bodies.

### Error handling

`GlobalExceptionHandler` turns every exception into the `ApiResponse` failure format (see [api.md](api.md)):

- **Services** throw `ApiException(ErrorCode, message)` and never build error responses themselves.
- **Messages:** only messages the code wrote itself reach the client. Library exception text, stack traces and submitted values never do.
- **Unexpected exceptions** are logged with their stack trace and returned as `INTERNAL_ERROR`.

### Data

See [database.md](database.md). Flyway owns the schema, and Hibernate only validates it. Telegram messages are immutable once stored.

### Current user and security

Controllers get the signed-in user's ID from `CurrentUserProvider` (implemented by `SecurityCurrentUserProvider`, which reads the Spring Security session) and pass it to services, so services never decide whose data to read.

See [api.md](api.md#authentication) for sessions, CSRF, CORS and sign-in rate limiting.


## Frontend (`frontend/`)

Next.js 16 App Router with Cache Components, React 19, TypeScript (strict), Tailwind CSS 4, shadcn/ui (Radix) and Lucide icons. The design follows `docs/ui-reference/`. Design tokens (colours, radius) are in `app/globals.css`.

| Path | Contents |
|---|---|
| `app/(auth)/login` | Sign-in page |
| `app/(app)/layout.tsx` | Signed-in shell: header and sidebar (dashboard.jpg) |
| `app/(app)/(inbox)/` | Message list column plus main pane: `/` (dashboard) and `/messages/[id]` (detail) |
| `app/(app)/settings/` | Settings: section list plus form (settings.jpg layout inside the shell) |
| `components/ui/` | shadcn primitives plus `CountBadge`, `Kbd`, `ProgressBar` |
| `components/layout/` | `AppHeader`, `AppSidebar`, `SidebarNavItem`, `UserCard`, `AppLogo`, sidebar state |
| `features/messages/` | List column, list item, search, date filter, detail view, delete dialog; `lib/` (formatting, grouping, date ranges); `hooks/` (data and URL filters) |
| `features/dashboard/` | Dashboard home, stat cards, activity chart; greeting helpers |
| `features/settings/`, `features/auth/` | Settings sections; login form and validation |
| `hooks/` | `useNow` (client clock), keyboard shortcuts |
| `types/` | TypeScript mirrors of the backend DTOs |
| `providers/` | `QueryProvider` (shared API cache) |
| `lib/` | `config.ts` (public env), `api-client.ts` (requests, CSRF, errors), `query-client.ts` (cache settings and keys), `query-state.ts`, `session-redirect.ts` (leaving to and returning from sign-in) |

### Data flow

Component → hook → TanStack Query cache → `apiRequest` → REST API

- **Hooks:** components never fetch directly. The data hooks (`useMessages`, `useMessage`, `useDashboardStats`, `useCurrentUser`) return a `QueryState` (`loading`, `error` or `success`), so every view handles all three states. The actions are `signIn`, `useSignOut` and `deleteMessage`.
- **Cache:** components that need the same data share one request. Deleting a message refreshes the lists and the statistics.
- **Freshness:** data older than 5 seconds is reloaded when the user comes back to the page from another tab or window. There is no polling, because it would keep the session alive and defeat `SESSION_TIMEOUT`.
- **Requests go straight from the browser to the backend**, not through Next.js, so the backend sees the real client IP that its sign-in lockout depends on.

### Sign-in state

The backend enforces access. When it answers `401`, the frontend opens `/login?next=<current page>` and returns there after sign-in; `next` only accepts paths on this website. Sign-out and expired sessions use a full page load and hide the old page, so messages can't be seen again with the browser's Back button.

Message filters (`q`, `from`, `to`, `sort`) live in the URL, so filtered views can be bookmarked, and the header search, sidebar and toolbar stay in sync.

### Dates and time zones

"Today", "Yesterday", the greeting and the dashboard boundaries depend on the viewer's clock and time zone. They render on the client only (`useNow` returns `null` during server rendering), which avoids hydration mismatches. The dashboard sends the browser's time zone to the API.

## Deployment

Docker Compose runs MySQL, the backend, the website and a Caddy reverse proxy (see [deployment.md](deployment.md)).

- **One address:** Caddy sends `/api/*` to the backend and everything else to Next.js, so cookies are same-origin. `/actuator` is not reachable from outside.
- **Client IP:** the backend trusts the proxy's `X-Forwarded-*` headers (`SERVER_FORWARD_HEADERS_STRATEGY=native`), and Caddy discards any that clients send, so the sign-in lockout can't be bypassed with a fake address. This is set only in Compose, where nothing but the proxy can reach the backend.
- **Logs:** Caddy's log leaves out request headers and URLs, which can contain the webhook secret, session cookies and search text.
- **One backend instance:** sessions and the sign-in lockout are kept in memory.

## Reference-to-PIM mapping (approved)

| Reference (dashboard.jpg) | PIM |
|---|---|
| "Luma" logo | "PIM" with an icon badge |
| Inbox / Pinned / Recent / Shared | All messages / Today / This week / This month (with counts) |
| Notebooks | Recent days (last 5 days, with counts) |
| User card plan, notes and AI counters, Upgrade | @username, message counts, Sign out |
| "+ New" / "+ New Note" | Open the Telegram bot (`NEXT_PUBLIC_TELEGRAM_BOT_USERNAME`) |
| Templates / Date / select icon | Date-range filter / sort newest or oldest / clear filters |
| Continue where you left off | Latest message |
| Recently Edited | Recent Messages |
| Notes / Streak / AI Assists / Words | Total / Today / This week / This month, plus a 30-day activity chart |
| List footer counters | Total, this week, time since last message, matching/total |
