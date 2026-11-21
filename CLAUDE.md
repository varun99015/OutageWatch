# CLAUDE.md — OutageWatch

## Project

**OutageWatch** is a Java 17 / Spring Boot 3.x microservices lab project: a
crowd-sourced neighbourhood outage tracker. Residents report power / water /
internet outages. An outage becomes **active** only when **N=5 independent
reports** arrive for the same `area + type` within a **rolling 15-minute
window**. Confirmed outages publish an `OutageConfirmed` event and log a mock
notification. Outages auto-resolve after **30 minutes** without new reports.

## Repository layout

- `api-gateway/` — Spring Cloud Gateway, global JWT filter, route table (port 8080)
- `subscriber-service/` — register, login, issue JWT, store user + area (port 8081, DB `subscriber_db`)
- `report-service/` — `POST/GET /reports`, Feign to subscriber-service, RabbitMQ publisher (port 8082, DB `report_db`)
- `insights-service/` — consumes `ReportSubmitted`, threshold logic, active outages, scheduler, `OutageConfirmed` publisher (port 8083, DB `insights_db`)
- `docs/` — PROGRESS, ARCHITECTURE, API, DECISIONS, RUBRIC_MAPPING, TEST_REPORT, RESILIENCE_DEMO, CONTRIBUTIONS, REPORT_DRAFT
- `scripts/` — demo + smoke test shell scripts
- `docker/` — PostgreSQL init script, Dockerfiles

## Commands

```bash
# Full build + test (run after EVERY phase before committing)
mvn clean verify

# Just tests for one module
mvn -pl subscriber-service test

# Build without tests (use sparingly; CI-style flows always run them)
mvn clean install -DskipTests

# Bring up the stack
docker compose up --build -d
docker compose ps

# Tear down (keeps volumes)
docker compose down

# Tear down and wipe volumes
docker compose down -v
```

## Conventions

1. **Phases.** Work follows the phases in the task spec (scaffold → subscriber →
   gateway → report → messaging → insights → resilience → compose → docs).
   Stop and summarize after each phase.
2. **Docs with every change.** `docs/PROGRESS.md` gets a dated entry after each
   phase; touch the relevant other docs in the same commit. Never leave docs
   behind.
3. **Commit per phase**, conventional-commit style
   (`feat:`, `test:`, `docs:`, `chore:`, `refactor:`, `fix:`).
4. **Never claim something works without running it.** Run `mvn clean verify`
   after every phase. Paste real Surefire output into `docs/TEST_REPORT.md`.
5. **Layered packages**: `controller / service / repository / dto / entity / config`.
   DTOs use Jakarta Validation. A single `@RestControllerAdvice` per service.
6. **Config externalised**: `application.yml` + environment variables. No secrets
   in git; secrets go in `.env` (git-ignored) and `.env.example` documents them.
7. **No scope creep** beyond the spec. Extras allowed: duplicate-report protection,
   `/outages/active?area=`, auto-resolve.
8. **Prefer simple.** When a requirement is ambiguous, take the simplest option
   that satisfies the rubric and record the choice in `docs/DECISIONS.md`.
9. **Do not invent contribution claims** in `docs/CONTRIBUTIONS.md` — that file
   is a template the team fills in.

## Service-to-service contracts (summary)

- **Sync:** `report-service` → `subscriber-service` `GET /subscribers/{id}` (OpenFeign).
  On failure the circuit breaker opens and the Feign fallback accepts the report with
  `verified = false` and the area taken from the request body.
- **Async:** `report-service` publishes `ReportSubmitted` (durable queue
  `report.submitted`, exchange `outage.events`) to RabbitMQ. `insights-service`
  consumes it. On confirmation it publishes `OutageConfirmed` to the same exchange.
- **Idempotency:** a duplicate report from the same user in the same
  `area + type + window` is ignored by the insights service.

## Environment variables (see `.env.example`)

| Variable | Default | Used by |
|---|---|---|
| `JWT_SECRET` | (unset — fail fast in prod) | gateway, subscriber |
| `JWT_EXPIRATION_MS` | `86400000` | subscriber |
| `OUTAGE_THRESHOLD` | `5` | insights |
| `OUTAGE_WINDOW_MINUTES` | `15` | insights |
| `OUTAGE_AUTO_RESOLVE_MINUTES` | `30` | insights |
| `SPRING_DATASOURCE_URL` | per service | all |
| `SPRING_DATASOURCE_USERNAME` | per service | all |
| `SPRING_DATASOURCE_PASSWORD` | per service | all |

## Do not

- Do not add features outside the spec.
- Do not commit generated files, `.env`, or `target/`.
- Do not change the port / routing table in `docker-compose.yml` without updating
  `README.md`, `docs/ARCHITECTURE.md`, and `docs/API.md`.