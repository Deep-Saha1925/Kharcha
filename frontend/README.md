# Kharcha frontend

React + Vite + TypeScript client for the Kharcha REST API. It lives in the `frontend/` folder of the repo and talks to the backend over JSON only.

## Run

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

The API base URL defaults to `http://localhost:8081/api/v1`. To change it, copy `.env.example` to `.env.local` and edit `VITE_API_URL`. The backend must allow your frontend origin in `kharcha.cors.allowed-origins`.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Dev server with hot reload |
| `npm run build` | Type-check, then production build into `dist/` |
| `npm run preview` | Serve the production build locally |

## Structure

```
src/
├── api/        HTTP client (token refresh, error handling), endpoint wrappers, types
├── auth/       AuthContext: login, register, logout, session restore
├── hooks/      useLoad: fetch-on-change with stale-response protection
├── lib/        money and date helpers
├── components/ Layout, MonthNav, BarChart, BudgetMeter, ExpenseForm
└── pages/      Login, Dashboard, Expenses, Budgets
```

## Things worth knowing

- **Money** is parsed from text into integer paise with string handling, never `amount * 100`.
- **Sessions**: the access token stays in memory. The refresh token is in `localStorage` so a reload keeps you signed in. The client refreshes on a 401 and retries once. Refresh calls are single-flight, because the server rotates refresh tokens and reusing one revokes the whole session.
- **Timezones**: reports are requested with the browser's timezone, so "this month" matches the user's clock.
- **AI categorization**: expenses saved without a category show "Sorting…" and the list re-checks every 2 seconds (up to about 40 seconds) until the backend finishes.
