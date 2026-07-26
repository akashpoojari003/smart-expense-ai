# Expense Tracker — Microservices

This is the `expense-tracker-backend` monolith split into 5 independently deployable
Spring Boot services, wired together with **Eureka** (service discovery) and
**Spring Cloud Gateway** (API gateway / edge routing).

## Services

| Service | Port | Owns | Database |
|---|---|---|---|
| `eureka-server` | 8761 | Service registry | — |
| `api-gateway` | 8080 | Routing + JWT validation | — |
| `auth-service` | 8081 | Users, register/login, JWT issuance | `auth_db` |
| `expense-service` | 8082 | Expenses, Categories, AI categorization, Dashboard | `expense_db` |
| `insight-service` | 8083 | AI monthly insights (calls expense-service via Feign) | `insight_db` |

All client traffic goes through the Gateway (`:8080`) — the other services should not be
exposed publicly in a real deployment.

## Key architectural changes from the monolith

1. **Database per service.** `users`, `expenses`/`categories`, and `insights` used to share
   one Postgres database with foreign keys between them. Each service now has its own
   database, and cross-domain foreign keys (`expenses.user_id`, `insights.user_id`) are
   stored as plain values instead of JPA `@ManyToOne` relations.

2. **JWT validation moved to the edge.** The monolith's `JwtAuthFilter` ran inside every
   request. Now, `api-gateway` is the *only* place a token gets verified. On success it
   forwards the caller's identity downstream as trusted headers:
   - `X-User-Id` — used by expense-service and insight-service directly as the `userId`
     foreign key (no need to call auth-service to resolve an email to an ID)
   - `X-User-Email` — forwarded for completeness, not currently used downstream

   Each downstream service has a small `HeaderAuthFilter` that trusts these headers. This
   only holds if those services are unreachable except through the Gateway — enforce that
   with Docker network / security group rules in any real deployment.

3. **Insight generation now calls expense-service over the network.** The monolith's
   `InsightService` called `DashboardService` as a plain Java method. Now it's an OpenFeign
   client (`ExpenseServiceClient`) resolved via Eureka, with a `RequestInterceptor` that
   forwards the `X-User-Id` header onto the outgoing call.

4. **Secrets moved to environment variables.** The original `application.yml` had a live
   Gemini API key and JWT secret committed in plaintext — both now read from
   `GEMINI_API_KEY` / `JWT_SECRET` env vars. **Rotate the original Gemini key** before using
   this anywhere; it's been exposed.

## Running locally with Docker Compose

```bash
export JWT_SECRET=$(openssl rand -base64 48)
export GEMINI_API_KEY=your-new-rotated-key

docker compose up --build
```

This starts Postgres (with `auth_db`, `expense_db`, `insight_db` created on first boot),
Redis, Eureka, and all 4 application services. Give Eureka a few seconds to come up before
the others register — `depends_on` only waits for the container to start, not for Eureka
itself to be ready.

Once everything is registered (check `http://localhost:8761`), hit everything through the
gateway:

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Ada","email":"ada@example.com","password":"password123"}'

# Login (grab the token from the response)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ada@example.com","password":"password123"}'

# Create an expense (replace TOKEN)
curl -X POST http://localhost:8080/api/expenses \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"amount":450,"description":"Zomato order","expenseDate":"2026-07-20"}'

# Dashboard summary
curl http://localhost:8080/api/dashboard/summary -H "Authorization: Bearer TOKEN"

# Generate an insight (calls expense-service internally, then Gemini)
curl -X POST http://localhost:8080/api/insights/generate -H "Authorization: Bearer TOKEN"
```

## Running locally without Docker

Start in this order, giving each a few seconds to register with Eureka before starting
the next:

```bash
cd eureka-server   && mvn spring-boot:run   # wait for :8761 to be up
cd auth-service    && JWT_SECRET=... mvn spring-boot:run
cd expense-service && GEMINI_API_KEY=... mvn spring-boot:run
cd insight-service && GEMINI_API_KEY=... mvn spring-boot:run
cd api-gateway     && JWT_SECRET=... mvn spring-boot:run
```

You'll need Postgres running locally with `auth_db`, `expense_db`, and `insight_db`
created (see `postgres-init/init-databases.sql`), and Redis running for expense-service's
categorization cache.

## What's intentionally not included

- **Config Server** — each service still reads its own `application.yml` + env vars. Worth
  adding once you have more than a handful of services to keep config in sync.
- **Distributed tracing** (Zipkin/Jaeger) — you'll want this once you're debugging a
  request that crosses insight-service → expense-service.
- **Circuit breaker** (Resilience4j) around the Feign call in insight-service — right now,
  if expense-service is down, insight generation just fails with a 500. Worth wrapping in
  a fallback that returns a clear "try again later" instead.
- **Outbox pattern / async messaging** — everything here is synchronous (Feign, direct
  HTTP). Fine at this scale; revisit if you add more cross-service writes.
