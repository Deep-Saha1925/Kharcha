# Kharcha

An AI-powered expense tracker, built as a **pure JSON REST API** with Java and Spring Boot. There is no server-rendered UI: any frontend (React, Next.js, mobile, Postman) consumes the API separately.

*Kharcha* (खर्चा) is Hindi for "expense". This project is also a hands-on way to practice production-style backend engineering: auth, schema design, migrations, background jobs, external API integration, testing and deployment.

## Status

| Phase | Goal | Status  |
|---|---|---------|
| 0 | Project setup, Postgres, Flyway | Done    |
| 1 | Auth: register, login, JWT, refresh tokens, logout | Done    |
| 2 | Categories and expense CRUD, pagination, filters | Done |
| 3 | Budgets (monthly limits and live status) | Done |
| 4 | Reports (summary, daily, monthly) | Done |
| 5 | AI categorization (async, with fallback) | Done |
| 6 | Receipt upload/parsing and natural-language entry | Planned |
| 7 | Hardening: Testcontainers, Redis, rate limiting, CI, deploy | Planned |

## Tech stack

- Java 21, Spring Boot 4.x (Web MVC, Data JPA, Validation, Security, Actuator)
- PostgreSQL 16, with schema managed by Flyway (Hibernate only validates)
- JWT access tokens via jjwt, plus rotating refresh tokens
- Docker Compose for local infrastructure
- Maven (with wrapper)

## Getting started

### Prerequisites

- JDK 21
- Docker Desktop
- Git

### Run locally

```bash
# 1. Start Postgres (host port 5433 -> container 5432)
docker compose up -d

# 2. Start the API
./mvnw spring-boot:run
```

Flyway applies all migrations on startup. Check it is alive:

```bash
curl http://localhost:8081/actuator/health
```

The port is set by `server.port` in `application.yml`.

### Configuration

| Property | Env variable | Default (dev only) | Notes |
|---|---|---|---|
| `kharcha.jwt.secret` | `KHARCHA_JWT_SECRET` | dev placeholder | Must be 32+ bytes. Always override outside local dev. |
| `kharcha.jwt.access-ttl-seconds` | | `900` | Access token lifetime (15 min) |
| `kharcha.jwt.refresh-ttl-days` | | `30` | Refresh token lifetime |
| `spring.datasource.url` | | `jdbc:postgresql://localhost:5433/kharcha` | |

Never commit real secrets.

## API overview

All routes are under `/api/v1`. Errors are always JSON:

```json
{
  "timestamp": "2026-12-08T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "amountMinor must be greater than 0",
  "path": "/api/v1/expenses"
}
```

### Auth (public)

| Method | Path | Description |
|---|---|---|
| POST | `/auth/register` | Create an account |
| POST | `/auth/login` | Returns access and refresh tokens |
| POST | `/auth/refresh` | Rotates the refresh token, returns a new pair |
| POST | `/auth/logout` | Revokes the refresh token family |
| GET | `/reports/summary?month=2026-12&zone=Asia/Kolkata` | Month total, vs last month, by category |
| GET | `/reports/daily?month=2026-12` | Zero-filled daily series |
| GET | `/reports/monthly?year=2026` | Zero-filled 12-month series |

### Authenticated (send `Authorization: Bearer <accessToken>`)

| Method | Path | Description |
|---|---|---|
| GET | `/users/me` | Current user |
| GET | `/categories` | Default categories plus your own |
| POST | `/categories` | Create a custom category |
| POST | `/expenses` | Create an expense |
| GET | `/expenses` | List with pagination and filters |
| GET | `/expenses/{id}` | Get one expense |
| PUT | `/expenses/{id}` | Update an expense |
| DELETE | `/expenses/{id}` | Delete an expense |
| GET/POST | `/budgets` | List / create a monthly budget (category or overall) |
| PUT/DELETE | `/budgets/{id}` | Update the limit / delete |
| GET | `/budgets/status?month=2026-12&zone=Asia/Kolkata` | Spent vs limit per budget |

`GET /expenses` query params: `from`, `to` (ISO-8601 instants), `categoryId`, `page` (0-based), `size` (max 100).

## Design decisions

**Money** is stored as `amount_minor` (a `long`, e.g. paise) plus a currency code. Floating point is never used for money.

**Auth** uses short-lived stateless JWT access tokens (15 min) and long-lived refresh tokens that are stored server-side so they can be revoked:
- Refresh tokens are random opaque strings; only their SHA-256 hash is stored.
- Every refresh rotates the token. Tokens belong to a family (one per login).
- Presenting an already-revoked token revokes the whole family (theft detection).
- **AI categorization** runs asynchronously: the expense is saved as `PENDING` and categorized after commit by a bounded worker pool. The DB row is the job queue, and a sweeper retries stuck rows. The LLM only ever sees merchant and note text, can only choose from the user's category list, and its output is validated. Without an API key, keyword rules are used. **Privacy:** when a key is configured, merchant and note text are sent to Anthropic's API.

**Ownership**: the user id always comes from the verified token, never from the request. Another user's resource returns 404, not 403, so ids can't be probed.

**Time** is handled in UTC (`Instant` / `TIMESTAMPTZ`); clients convert to local time.

**Schema** changes only through Flyway migrations in `src/main/resources/db/migration`. `ddl-auto` is `validate`.

## Project structure

```
src/main/java/com/kharcha/kharcha
├── auth        registration, login, JWT, refresh tokens
├── user        user entity and /users/me
├── category    default and custom categories
├── expense     expense CRUD, filters, pagination
├── common      security config, exceptions, global error handler
└── KharchaApplication.java
```

Layering: controller -> service -> repository. DTOs (Java records) are separate from JPA entities; entities are never returned from controllers.

## Roadmap ideas

- Budgets per category and period
- Monthly and category reports
- LLM-based auto-categorization via a background job, with an "Uncategorized" fallback
- Receipt upload and parsing; natural-language expense entry
- Testcontainers integration tests, Redis caching and rate limiting, idempotency keys, CI/CD

## Troubleshooting

- **`password authentication failed` or odd timezone errors on startup**: another Postgres is probably holding port 5432. Kharcha's container uses host port 5433.
- **`Port 8080 was already in use`**: change `server.port`.
- **IntelliJ "JVM target 5" error**: reload the Maven project and set the project SDK and language level to 21.
