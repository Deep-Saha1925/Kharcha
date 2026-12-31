# Kharcha

An AI-powered expense tracker: a **JSON REST API** built with Java and Spring Boot, plus a separate React frontend. There is no server-rendered UI; any client (the bundled React app, a mobile app, Postman) consumes the API.

*Kharcha* (खर्चा) is Hindi for "expense". The project doubles as a hands-on exercise in production-style backend engineering: auth, schema design, migrations, aggregation queries, background jobs, external API integration and (next) testing and deployment.

## Live demo

| | URL |
|---|---|
| Web app | https://kharcha-frontend-inky.vercel.app/ |
| API base | https://kharcha-aznf.onrender.com/api/v1 |
| Health check | https://kharcha-aznf.onrender.com/actuator/health |

Register an account in the web app to try it. The API runs on a free Render instance, so the first request after a quiet period can take a minute or more. This is a demo, so don't enter sensitive data or reuse an important password.

## Status

| Phase | Goal | Status |
|---|---|---|
| 0 | Project setup, Postgres, Flyway | Done |
| 1 | Auth: register, login, JWT, rotating refresh tokens, logout | Done |
| 2 | Categories and expense CRUD, pagination, filters | Done |
| 3 | Budgets with live monthly status | Done |
| 4 | Reports: summary, daily and monthly series | Done |
| 5 | AI categorization (async, with keyword fallback) | Done |
| UI | React frontend (`frontend/`) | Done |
| 6 | Natural-language entry, receipt upload and parsing | Planned |
| 7 | Hardening: Testcontainers, Redis rate limiting, idempotency keys, Docker, CI/CD | In progress (Docker and deployment done) |

## Tech stack

**Backend**
- Java 21, Spring Boot 4.x (Web MVC, Data JPA, Validation, Security, Actuator)
- PostgreSQL 16 with Flyway migrations (Hibernate only validates the schema)
- JWT access tokens (jjwt) plus server-side rotating refresh tokens
- springdoc-openapi 3.x for Swagger UI
- Optional: Anthropic API for LLM categorization (keyword rules work without it)
- Maven wrapper, Docker Compose for local Postgres

**Frontend**
- React, TypeScript, Vite, React Router (no UI framework, hand-written CSS)

## Getting started

### Prerequisites

- JDK 21, Docker Desktop, Git
- Node 20.19+ (only for the frontend)

### Run the backend

```bash
docker compose up -d          # Postgres on host port 5432
./mvnw spring-boot:run        # API on http://localhost:8081
```

Flyway applies all migrations on startup.

- Health: `GET http://localhost:8081/actuator/health`
- Swagger UI: `http://localhost:8081/swagger-ui.html`. Log in via `POST /api/v1/auth/login`, click **Authorize** and paste only the access token.

The ports are set by `spring.datasource.url` and `server.port` in `application.yaml`.

### Run the frontend

```bash
cd frontend
npm install
npm run dev                   # http://localhost:5173
```

The frontend reads `VITE_API_URL` (default `http://localhost:8081/api/v1`). See `frontend/README.md`.

### Configuration

| Property | Env variable | Default (dev only) | Notes |
|---|---|---|---|
| `kharcha.jwt.secret` | `KHARCHA_JWT_SECRET` | dev placeholder | 32+ bytes. Always override outside local dev. |
| `kharcha.jwt.access-ttl-seconds` | | `900` | Access token lifetime (15 min) |
| `kharcha.jwt.refresh-ttl-days` | | `30` | Refresh token lifetime |
| `kharcha.cors.allowed-origins` | `KHARCHA_CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Comma-separated browser origins |
| `kharcha.ai.api-key` | `ANTHROPIC_API_KEY` | empty | Empty means keyword rules only, no external calls |
| `kharcha.ai.model` | | `claude-haiku-5-5` | Model used for categorization |
| `kharcha.ai.daily-call-limit` | | `500` | In-memory cap on LLM calls per day |
| `spring.datasource.url` | | `jdbc:postgresql://localhost:5432/kharcha` | |

Never commit real secrets or API keys.

## Deployment

| Part | Host | Notes |
|---|---|---|
| Frontend | Vercel | Root directory `frontend`, with `VITE_API_URL` set to the API base URL |
| API | Render | Built from the `Dockerfile`, health check `/actuator/health` |
| Database | Neon (PostgreSQL) | Flyway migrates on startup |

The API runs with `SPRING_PROFILES_ACTIVE=prod` (`application-prod.yaml`), which requires the database, JWT and CORS variables and turns Swagger UI off. See `.env.prod.example` for the list.

`SPRING_DATASOURCE_URL` must not contain the username or password: use `jdbc:postgresql://HOST/DBNAME?sslmode=require` and set the credentials separately.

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

### Public

| Method | Path | Description |
|---|---|---|
| POST | `/auth/register` | Create an account |
| POST | `/auth/login` | Returns access and refresh tokens |
| POST | `/auth/refresh` | Rotates the refresh token, returns a new pair |
| POST | `/auth/logout` | Revokes the refresh token family |

### Authenticated (`Authorization: Bearer <accessToken>`)

| Method | Path | Description |
|---|---|---|
| GET | `/users/me` | Current user |
| GET, POST | `/categories` | Default plus own categories / create a custom one |
| POST | `/expenses` | Create an expense (uncategorized ones are sorted by AI in the background) |
| GET | `/expenses` | List. Params: `from`, `to` (ISO instants, `to` exclusive), `categoryId`, `page`, `size` (max 100) |
| GET, PUT, DELETE | `/expenses/{id}` | Read, update, delete |
| GET, POST | `/budgets` | List / create a monthly budget (per category, or overall) |
| PUT, DELETE | `/budgets/{id}` | Change the limit / remove |
| GET | `/budgets/status?month=2026-12&zone=Asia/Kolkata` | Spent vs limit for each budget |
| GET | `/reports/summary?month=&zone=&currency=` | Month total, change vs last month, by category |
| GET | `/reports/daily?month=&zone=&currency=` | Zero-filled daily series |
| GET | `/reports/monthly?year=&zone=&currency=` | Zero-filled 12-month series |

Expense responses include `categorizationStatus`: `NOT_NEEDED`, `PENDING` or `DONE`.

## Design decisions

**Money** is stored as `amount_minor` (a `long`, e.g. paise) plus a currency code. Floating point is never used. Reports and budgets never mix currencies.

**Auth** pairs short-lived stateless JWT access tokens (15 min) with long-lived refresh tokens stored server-side so they can be revoked:
- Refresh tokens are random opaque strings; only their SHA-256 hash is stored.
- Every refresh rotates the token. Tokens belong to a family (one per login).
- Presenting an already-revoked token revokes the whole family (theft detection).

**Ownership**: the user id always comes from the verified token, never from the request. Another user's resource returns 404, not 403, so ids can't be probed.

**Time** is stored in UTC (`Instant` / `TIMESTAMPTZ`). Reports and budget status take a client-supplied timezone to bucket days and months. Only region ids such as `Asia/Kolkata` are accepted, because Postgres reads numeric offsets with an inverted sign.

**Schema** changes only through Flyway migrations (`V1` users, `V2` refresh tokens, `V3` categories and expenses, `V4` budgets, `V5` AI categorization). `ddl-auto` is `validate`.

**Budgets** store only the limit. Spent amounts are computed from expenses on demand, so they cannot drift. Uniqueness is enforced by a database index, with a friendlier check in code.

**Reports** aggregate in SQL (`GROUP BY`) and zero-fill gaps so charts need no patching. Indexes `idx_expenses_user_spent` and `idx_expenses_user_cat` back the main queries.

**AI categorization** is asynchronous. An expense without a category is saved as `PENDING` and categorized after commit by a bounded worker pool; the database row is the job queue and a scheduled sweeper retries stuck rows. No DB transaction is held during the LLM call. The model only sees merchant and note text, can only choose from the user's category list, and its output is validated against that list. If the LLM is unavailable, over its daily cap, or not configured, keyword rules take over.
> **Privacy:** when an API key is configured, merchant and note text are sent to Anthropic's API.

**CORS** origins come from configuration, never `*`.

## Project structure

```
.
├── src/main/java/com/kharcha/kharcha
│   ├── auth        registration, login, JWT, refresh tokens
│   ├── user        user entity and /users/me
│   ├── category    default and custom categories
│   ├── expense     expense CRUD, filters, pagination
│   ├── budget      budgets and monthly status
│   ├── report      summary, daily and monthly reports
│   ├── ai          async categorization, LLM client, keyword fallback, sweeper
│   └── common      security and CORS config, exceptions, error handler, helpers
├── src/main/resources/db/migration   Flyway migrations
├── frontend/                         React + Vite + TypeScript client
├── docker-compose.yml
└── pom.xml
```

Layering is controller, service, repository. DTOs (Java records) are separate from JPA entities, and entities are never returned from controllers.

## Roadmap

- **Phase 6**: natural-language entry ("450 uber to airport yesterday"), receipt upload and parsing
- **Phase 7**: Testcontainers integration tests, Redis-backed rate limiting and per-user AI cost caps, idempotency keys, a passing CI pipeline, structured logging
- Later: refresh token in an HttpOnly cookie, CSV import, multi-currency conversion, shared expenses

## Troubleshooting

- **`password authentication failed` or odd timezone errors on startup**: another Postgres is probably holding port 5432. Stop it, or change the port in both `docker-compose.yml` and `application.yaml`.
- **`Port 8080 was already in use`**: change `server.port` (this project uses 8081).
- **IntelliJ "JVM target 5" error**: reload the Maven project and set the project SDK and language level to 21.
- **Browser shows a CORS error**: add the frontend origin to `kharcha.cors.allowed-origins` and restart the backend.

## Author

- Deep Saha