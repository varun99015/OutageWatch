# OutageWatch — Lab Project Report Draft

**Project Name:** OutageWatch  
**Architecture:** Microservices with Spring Boot 3.3.5, Spring Cloud Gateway, OpenFeign, Resilience4j, RabbitMQ, PostgreSQL.  
**Platform & Tools:** Java 21, Maven Multi-Module, Docker Compose.  

---

## 1. Executive Summary & Overview

OutageWatch is a resilient, crowd-sourced neighbourhood utility outage tracker. The platform enables local residents to report utility disruptions across three critical categories: **Power**, **Water**, and **Internet**. 

To eliminate false positives and spam reports, OutageWatch employs an event-driven consensus algorithm: an outage in a specific neighbourhood and category is confirmed and marked **ACTIVE** only after **N=5 independent, verified reports** arrive within a **15-minute rolling window**. Confirmed outages emit asynchronous events and mock notifications. Outages are automatically resolved after **30 minutes** of report inactivity.

---

## 2. Microservice Architecture & Data Isolation

The system consists of four autonomous services, each with strict single-responsibility boundaries and private database schemas:

1. **`api-gateway` (Port 8080):**
   - Single point of entry for external clients built on Spring Cloud Gateway.
   - Enforces authentication using a reactive `JwtAuthenticationFilter`.
   - Protects downstream services by inspecting tokens, forwarding user metadata via `X-User-Id` and `X-User-Area` headers, and exposing public auth routes.
2. **`subscriber-service` (Port 8081, DB: `subscriber_db`):**
   - Manages resident registration, authentication, BCrypt password hashing, and JJWT token generation.
   - Exposes `GET /subscribers/{id}` for synchronous user validation.
3. **`report-service` (Port 8082, DB: `report_db`):**
   - Ingests reports (`POST /reports`) and verifies reporter identity via an OpenFeign client to `subscriber-service`.
   - Employs Resilience4j Circuit Breaker and fallback handling: if `subscriber-service` is unreachable, reports are accepted with `verified = false` using the caller's requested area.
   - Publishes `ReportSubmittedEvent` messages asynchronously to RabbitMQ.
4. **`insights-service` (Port 8083, DB: `insights_db`):**
   - Consumes `ReportSubmittedEvent` messages from a durable RabbitMQ queue (`report.submitted`).
   - Implements idempotent deduplication (ignoring repeated reports from the same user within 15 minutes) and excludes unverified reports from confirmation thresholds.
   - Triggers outage confirmation when distinct verified reporters reach N=5, emitting `OutageConfirmedEvent`.
   - Runs a periodic background scheduler auto-resolving inactive outages after 30 minutes.

### Database Isolation (Rubric Criterion 1: 4 Marks)
Services strictly adhere to the Database-per-Service pattern. As defined in `docker/postgres/init-multiple-dbs.sh`, PostgreSQL provisions three completely isolated databases (`subscriber_db`, `report_db`, and `insights_db`) assigned to distinct database users (`subscriber_user`, `report_user`, and `insights_user`). No service has access to tables belonging to other services; all data sharing occurs strictly across HTTP Feign interfaces or RabbitMQ message contracts.

---

## 3. Communication Patterns (Rubric Criterion 2: 4 Marks)

- **Synchronous Communication:**  
  When a report is received, `report-service` initiates a synchronous HTTP call to `subscriber-service` (`GET /subscribers/{id}`) using Spring Cloud OpenFeign. This verifies user existence and pulls their registered neighborhood area.
- **Asynchronous Communication:**  
  Upon persisting a report, `report-service` publishes a `ReportSubmittedEvent` payload (JSON serialized via `Jackson2JsonMessageConverter`) to the `outage.events` topic exchange. The `insights-service` asynchronously consumes the message from the durable `report.submitted` queue.

---

## 4. Resilience Architecture (Rubric Criterion 3: 4 Marks)

OutageWatch provides end-to-end fault tolerance against service and broker degradation:
1. **Downstream Service Failure (subscriber-service):**  
   Protected by a Resilience4j Circuit Breaker with timeout and fallback. When `subscriber-service` crashes or fails to respond, `SubscriberClientFallback` intercepts the failure. The report is still accepted, preserved with the client-submitted area, and flagged with `verified = false`. This guarantees zero ingestion loss while preserving data integrity for consensus thresholds.
2. **Consumer Service Failure (insights-service):**  
   RabbitMQ uses durable queues and persistent delivery modes. If `insights-service` goes offline, reports continue to be accepted by `report-service`, and events queue up safely in RabbitMQ. When `insights-service` restarts, it processes all buffered messages and catches up automatically.
3. **Automated Demonstrations:**  
   Runnable scripts (`scripts/resilience-demo.sh` and `scripts/resilience-demo.ps1`) along with step-by-step walkthroughs in `docs/RESILIENCE_DEMO.md` verify both scenarios under real system conditions.

---

## 5. Security & Authentication (Rubric Criterion 4: 3 Marks)

Security is centralized at `api-gateway`:
- The `JwtAuthenticationFilter` validates cryptographic HMAC-SHA256 signatures and expiration dates on incoming Bearer tokens.
- Invalid, expired, or missing tokens receive an immediate `401 Unauthorized` response.
- Public routes (`/auth/login`, `/auth/register`, `/actuator/**`) bypass token checks.
- Authenticated requests are augmented with trusted headers (`X-User-Id`, `X-User-Area`) before being forwarded downstream.

---

## 6. JUnit Testing Summary (Rubric Criterion 5: 5 Marks)

Comprehensive testing was conducted across all modules with real Surefire executions:
- **Total Tests Run:** 37
- **Failures:** 0
- **Errors:** 0
- **Pass Rate:** 100%

Key test groups include:
- `JwtAuthenticationFilterTest` (Gateway JWT verification & routing)
- `AuthControllerTest` & `SubscriberControllerTest` (WebMvcTest & MockMvc)
- `SubscriberIntegrationTest` (Full registration, login, and retrieval integration flow with H2)
- `ReportServiceTest` (Unit testing verified flows and Resilience4j circuit breaker fallback)
- `OutageThresholdLogicTest` (Pure unit tests verifying 4 reports < threshold, 5 reports = confirmed, duplicate suppression, and 30-min auto-resolve)

---

## 7. Individual Contributions Template

*(To be filled in by individual group members using `docs/CONTRIBUTIONS.md`)*
- **My Role:** [Backend Architecture / Service Development / Testing & DevOps]
- **Services Owned:** [subscriber-service / api-gateway / report-service / insights-service]
- **Key Files & Tests Written:** [List files and tests implemented]
- **Challenges Encountered & Solutions:** [Describe resilience, async eventing, or gateway routing challenges]
- **Key Learnings:** [Microservices independence, circuit breakers, message broker buffering]
