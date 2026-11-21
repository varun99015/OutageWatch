# Rubric Mapping

Each rubric item is listed below with the exact files, classes, configs, and
demo steps that satisfy it. This document is filled in progressively as phases
complete. **Last full pass: Phase 9 (final).**

> ✅ = satisfied and verified by running the system
> 🟡 = in progress / planned

| # | Rubric criterion | Status | Evidence |
|---|---|---|---|
| 1a | Each service has its own separate database | 🟡 | `docker/postgres/init-multiple-dbs.sh` creates `subscriber_db`, `report_db`, `insights_db` with distinct users; each service's `application.yml` points at its own DB |
| 1b | No cross-service table access | 🟡 | Only own repositories used; cross-service data fetched via Feign/events. See `docs/ARCHITECTURE.md#services--data-ownership` |
| 2a | Synchronous cross-service call | 🟡 | `report-service` → `subscriber-service` via `SubscriberClient` (OpenFeign) |
| 2b | Asynchronous cross-service event | 🟡 | `ReportSubmitted` published by `report-service`, consumed by `insights-service`; `OutageConfirmed` published on confirmation |
| 3 | Resilience demo: one service down, others still answer | 🟡 | `scripts/resilience-demo.sh` + `docs/RESILIENCE_DEMO.md` |
| 4 | Authentication checked at the gateway | 🟡 | `api-gateway` `JwtAuthenticationFilter`; public routes `/auth/**` |
| 5a | Project overview | 🟡 | `README.md`, `docs/ARCHITECTURE.md` |
| 5b | JUnit testing report | 🟡 | `docs/TEST_REPORT.md` (real Surefire output) |
| 5c | Individual contribution | 🟡 | `docs/CONTRIBUTIONS.md` (template for team to fill) |
