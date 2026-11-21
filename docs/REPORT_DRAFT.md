# REPORT_DRAFT.md

> Submission-ready report draft. Updated after each phase.

---

## 1. Project Overview

OutageWatch is a crowd-sourced neighbourhood outage tracker implemented as a
Java 21 / Spring Boot 3.x microservices system. Residents report power, water,
or internet outages in their area. The system confirms an outage only when
≥ 5 independent reports arrive for the same `area + type` within a rolling
15-minute window. Confirmed outages publish an `OutageConfirmed` event and log
a mock notification. Active outages auto-resolve after 30 minutes with no new
reports.

The system demonstrates:
- Database-per-service (PostgreSQL: `subscriber_db`, `report_db`, `insights_db`)
- Synchronous communication (OpenFeign: report-service → subscriber-service)
- Asynchronous communication (RabbitMQ durable queue)
- Resilience (Resilience4j circuit breaker + timeout + fallback; broker durability)
- Security (JWT validation at the API gateway)

---

## 2. Architecture

See `docs/ARCHITECTURE.md` for components, data ownership, sync/async flows,
and sequence diagrams.

---

## 3. Rubric Mapping

See `docs/RUBRIC_MAPPING.md` for the criterion-by-criterion evidence table.

---

## 4. Testing Report

See `docs/TEST_REPORT.md` for test classes, counts, and real Surefire results.

---

## 5. Individual Contributions

See `docs/CONTRIBUTIONS.md` (template — filled in by team).

---

## 6. How to Run

```bash
# Build + test
mvn clean verify

# Start stack
docker compose up --build -d

# Demo
./scripts/demo-smoke.sh
./scripts/resilience-demo.sh
```