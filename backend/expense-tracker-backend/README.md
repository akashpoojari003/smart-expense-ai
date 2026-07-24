# Expense Tracker Backend — Week 1

Auth + Expense CRUD, built with Spring Boot 3, Spring Security (JWT), Spring Data JPA, and PostgreSQL.

## Run locally

1. Start Postgres and Redis:
   ```
   docker compose up -d
   ```

2. Set your Anthropic API key (get one at https://console.anthropic.com/settings/keys):
   ```
   export ANTHROPIC_API_KEY=sk-ant-...
   ```
   The app runs fine without this set — expenses just won't get auto-categorized, and the AI categorize button/endpoint will silently no-op. Nothing breaks.

3. Run the app:
   ```
   ./mvnw spring-boot:run
   ```
   (or run `ExpenseTrackerApplication` from your IDE)

The app starts on `http://localhost:8080`. Tables are auto-created via `ddl-auto: update` and default categories are seeded via `data.sql` — fine for dev, switch to Flyway/Liquibase migrations before this goes anywhere near production.

## AI auto-categorization (Week 3)

When you create an expense **without** a `categoryId`, the backend calls the Claude API (`claude-haiku-4-5-20251001` — fast and cheap, right choice for a high-volume classification task) to pick the best-fitting category from your category list.

**Redis cache layer:** before calling the API, the description is normalized (lowercased, digits/punctuation stripped — so "Zomato order 450" and "Zomato Order #4501" hash to the same key) and checked against Redis. Only high-confidence results (≥ 0.85 by default, configurable via `app.ai.anthropic.cache-confidence-threshold`) get cached, for 90 days by default. This means the first "Zomato" expense costs an API call; every one after that is a Redis lookup.

**Manual trigger:**
```
POST /api/expenses/{id}/categorize
Authorization: Bearer <token>
```
Re-runs categorization on an existing expense — useful for entries saved without a category, or to retry after adding new categories.

**Resilience:** if the API key isn't set, the API call fails, or the response can't be parsed, the expense still saves — it's just left uncategorized. Categorization failures are logged as warnings, never thrown as errors up to the user.

## AI-generated insights (Week 4)

```
GET  /api/insights/latest
POST /api/insights/generate?month=2026-07&force=false
```

`generate` builds a monthly summary the same way the dashboard does (totals, category breakdown, month-over-month change — all computed in Java) and hands that *structured, already-aggregated* JSON to `claude-sonnet-5`, asking for a one-sentence summary and 3 short actionable tips. The model never sees raw transactions and is explicitly told not to do arithmetic — it only interprets numbers Java already computed. This matters: it keeps the tips grounded in real figures instead of the model inventing or miscalculating them.

**Caching:** insights are stored in the `insights` table and reused for 24 hours (`app.ai.anthropic.insights-cache-validity-hours`) unless `force=true` is passed — this is what backs the "regenerate" button on the frontend without letting it be spammed. `getLatest` just returns whatever was generated most recently, useful for showing something on first dashboard load without triggering a generation call.

If there's nothing to summarize yet (no expenses that month) or the AI call fails, `generate` returns a 4xx/5xx with a clear message rather than silently failing — unlike categorization, this is a user-initiated action, so it's fine (better, even) for it to surface an error.

## Try it

**Register:**
```
POST /api/auth/register
{
  "name": "Akash",
  "email": "akash@example.com",
  "password": "password123"
}
```

**Login:**
```
POST /api/auth/login
{
  "email": "akash@example.com",
  "password": "password123"
}
```
Both return a JWT `token` — send it as `Authorization: Bearer <token>` on all `/api/expenses/**` calls.

**List categories** (no auth required, for populating a dropdown):
```
GET /api/categories
```

**Create an expense:**
```
POST /api/expenses
Authorization: Bearer <token>
{
  "amount": 450.00,
  "description": "Zomato order",
  "categoryId": 1,
  "paymentMethod": "UPI",
  "expenseDate": "2026-07-15"
}
```
Note: `categoryId` is optional — leave it out and it'll be null for now. That's intentional; Week 3 wires up AI auto-categorization to fill it in when omitted.

**List expenses** (paginated, optional date range):
```
GET /api/expenses?page=0&size=20&start=2026-07-01&end=2026-07-31
Authorization: Bearer <token>
```

**Update / delete:**
```
PUT    /api/expenses/{id}
DELETE /api/expenses/{id}
```
Both enforce ownership — a user can't touch another user's expense (403 if they try).

## What's intentionally deferred
- Refresh tokens — currently a single 15-minute access token; fine for dev/demo, add refresh flow before treating this as production-grade
- Flyway/Liquibase migrations instead of `ddl-auto: update`
- Per-user rate limiting on `/insights/generate` beyond the cache window (fine for a portfolio project; add a proper rate limiter like Bucket4j before this is public-facing)

## Security notes for later
- `app.jwt.secret` in `application.yml` has a dev-only default — override via the `JWT_SECRET` env var anywhere this gets deployed
- CORS is currently open to `localhost:3000` and `localhost:5173` (CRA / Vite) — update `SecurityConfig.corsConfigurationSource()` once you have a deployed frontend URL
