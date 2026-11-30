# OutageWatch — Phase Log

_Entries are written after every phase. Format: `YYYY-MM-DD · Phase N` — date, what was done, decisions made, what's next._

- [x] Phase 1 — Scaffold & Multi-Module Architecture
- [x] Phase 2 — subscriber-service (Auth, JWT, User storage, H2 integration tests)
- [x] Phase 3 — api-gateway (Spring Cloud Gateway, Global JWT filter, header forwarding)
- [x] Phase 4 — report-service (Report endpoints, Feign client, Resilience4j Circuit Breaker)
- [x] Phase 5 — Messaging (RabbitMQ publisher in report-service, consumer in insights-service)
- [x] Phase 6 — insights-service (Threshold logic N=5, 15-min rolling window, auto-resolve)
- [x] Phase 7 — Resilience (Feign fallback tests, RabbitMQ durability, demo scripts)
- [x] Phase 8 — Docker Compose & Smoke Tests (Dockerfiles, multi-service compose, smoke test scripts)
- [x] Phase 9 — Documentation pass & Final verification

---

## Phase 1 — Scaffold & Multi-Module Architecture — 2026-11-21

**Done:**
- Corrected and finalized Maven multi-module parent `pom.xml` managing Spring Boot `3.3.5`, Spring Cloud `2023.0.3`, JJWT `0.12.6`, and Resilience4j `2.2.0`.
- Ensured `<parameters>true</parameters>` compiler argument for Spring 6 reflection compatibility.
- Set up independent module POMs: `api-gateway`, `subscriber-service`, `report-service`, `insights-service`.
- Created multi-database initialization script `docker/postgres/init-multiple-dbs.sh`.

---

## Phase 2 — subscriber-service — 2026-11-21

**Done:**
- Created `User` entity, `UserRepository`, `AuthService`, `JwtService`, `AuthController`, and `SubscriberController`.
- Configured stateless Spring Security permitting `/auth/**`, `/subscribers/**`, and `/actuator/**`.
- Created `GlobalExceptionHandler` with standardized error responses for validation, 401, 404, and 400.
- Added H2 and PostgreSQL dual-profile support (`schema.sql` and `application.yml`).
- Implemented comprehensive JUnit 5 tests (17 tests total):
  - `JwtServiceTest` (token creation, claims extraction, expiry, invalid signatures)
  - `AuthServiceTest` (registration, duplicate checks, login, credential verification)
  - `AuthControllerTest` (`@WebMvcTest` + MockMvc)
  - `SubscriberControllerTest` (`@WebMvcTest` + MockMvc)
  - `SubscriberIntegrationTest` (`@SpringBootTest` with full end-to-end flow)

---

## Phase 3 — api-gateway — 2026-11-21

**Done:**
- Built Spring Cloud Gateway module on port 8080.
- Implemented `JwtAuthenticationFilter` (GlobalFilter):
  - Allows public paths: `/auth/login`, `/auth/register`, `/actuator/**`.
  - Validates JWT signature and expiration, rejecting invalid or missing tokens with 401 Unauthorized.
  - Extracts subject (`userId`) and `area` claims and forwards them via `X-User-Id` and `X-User-Area` headers.
- Configured route definitions routing to `subscriber-service`, `report-service`, and `insights-service`.
- Implemented unit test suite in `JwtAuthenticationFilterTest` (6 tests passing).

---

## Phase 4 — report-service & Synchronous Feign Client — 2026-11-21

**Done:**
- Created `Report` entity (`id`, `reporterId`, `type`, `area`, `reportedAt`, `verified`) and repository.
- Implemented OpenFeign client `SubscriberClient` to `subscriber-service` with Resilience4j circuit breaker fallback `SubscriberClientFallback`.
- Report acceptance logic: if subscriber exists, marks `verified=true` and sets registered area; if service is down, fallback marks `verified=false` using request area.
- Implemented `ReportController` (`POST /reports`, `GET /reports`, `GET /reports/{id}`).
- Added `ReportServiceTest` and `ReportControllerTest` (7 tests passing).

---

## Phase 5 — Asynchronous Messaging (RabbitMQ) — 2026-11-21

**Done:**
- Configured durable topic exchange `outage.events`, durable queue `report.submitted`, and `Jackson2JsonMessageConverter`.
- Implemented `ReportPublisher` in `report-service` publishing `ReportSubmittedEvent`.
- Implemented `ReportConsumer` in `insights-service` listening to `report.submitted`.
- Set up durable queue `outage.confirmed` for broadcasted outage events.

---

## Phase 6 — insights-service & Threshold Engine — 2026-11-21

**Done:**
- Created `Outage` and `ReportLog` entities with repositories.
- Implemented rolling window algorithm (`OUTAGE_WINDOW_MINUTES = 15`) and threshold confirmation (`OUTAGE_THRESHOLD = 5`).
- Added deduplication: duplicate reports from the same user within 15 minutes are ignored.
- Filtered out unverified reports (`verified=false`) from counting towards threshold confirmation.
- Implemented auto-resolve scheduler (`@Scheduled`) checking active outages without new reports for 30 minutes.
- Implemented `OutageController` (`GET /outages/active?area=...`).
- Tested thoroughly in `OutageThresholdLogicTest` and `OutageControllerTest` (7 tests passing).

---

## Phase 7 — Resilience Implementation & Walkthrough — 2026-11-21

**Done:**
- Resilience4j Circuit Breaker & Timeout configured on Feign calls.
- Verified fallback path sets `verified = false` when subscriber-service is unreachable.
- Configured RabbitMQ durable queues for consumer downtime buffering.
- Created runnable scripts `scripts/resilience-demo.sh` and `scripts/resilience-demo.ps1`.
- Documented step-by-step commands and expected outputs in `docs/RESILIENCE_DEMO.md`.

---

## Phase 8 — Docker Compose & Smoke Tests — 2026-11-21

**Done:**
- Created production-ready Dockerfiles for all 4 services.
- Finalized `docker-compose.yml` with healthchecks, environment variables, network isolation, and volumes.
- Created executable smoke test scripts: `scripts/smoke-test.sh` and `scripts/smoke-test.ps1`.

---

## Phase 9 — Documentation Pass & Final Verification — 2026-11-21

**Done:**
- Executed `mvn clean test` across the entire multi-module project (37/37 tests passing, 0 failures).
- Packaged executable JARs for all services via `mvn package -DskipTests`.
- Completed all documentation: `RUBRIC_MAPPING.md`, `TEST_REPORT.md`, `ARCHITECTURE.md`, `API.md`, `REPORT_DRAFT.md`, `README.md`.

## Local Operations Dashboard — 2026-11-30

**Done:**
- Added a standalone, loopback-only browser dashboard for live Docker Compose service status.
- Added an animated dependency map, availability history, activity feed, and per-service start/stop controls.
- Restricted controls to the six fixed OutageWatch Compose services; stopping a service leaves other containers and persisted volumes untouched.
- Documented startup and local-only control behavior in the README.
