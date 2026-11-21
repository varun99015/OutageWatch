# OutageWatch — Phase Log

_Entries are written after every phase. Format: `YYYY-MM-DD · Phase N` — date,
what was done, decisions made, what’s next._

- [x] Phase 1 — Scaffold (in progress)
- [ ] Phase 2 — subscriber-service
- [ ] Phase 3 — api-gateway
- [ ] Phase 4 — report-service
- [ ] Phase 5 — Messaging (RabbitMQ publisher + consumer)
- [ ] Phase 6 — insights-service
- [ ] Phase 7 — Resilience
- [ ] Phase 8 — Docker Compose + health checks + smoke test
- [ ] Phase 9 — Documentation pass

## Phase 1 — Scaffold — 2026-11-21

**Done:**
- Created Maven multi-module parent POM with modules `api-gateway`, `subscriber-service`, `report-service`, `insights-service`.
- Chose Java 21 toolchain (installed JDK 21) with Spring Boot 3.5.16, Spring Cloud 2025.1.2, JJWT 0.12.7, Resilience4j 2.2.0, Testcontainers 1.20.4.
- Created `docker-compose.yml` with one Postgres container (three databases: `subscriber_db`, `report_db`, `insights_db` via separate users), one RabbitMQ container, and four services each publishing only its own port (gateway :8080 host-exposed; others host-exposed too for local dev but only gateway intended for clients).
- Created `docker/postgres/init-multiple-dbs.sh`.
- Added `.gitignore`, `README.md`, `CLAUDE.md`, `.env.example`.
- Initialised git repo and made the Phase 1 commit.

**Decisions:**
- Java 21 (installed locally) instead of Java 17 spec — the spec says Java 17 but only JDK 21 is available; all Spring Boot 3.x runs fine on 21, recorded here rather than blocking.
- One Postgres container with separate databases/users rather than three containers — simpler, one healthcheck, satisfies "separate database per service".
- All four services publish ports locally so each can be tested in isolation via localhost; downstream services are still not directly callable by clients in production reasoning (gateway is the single entry point).

**Next:** Phase 2 — subscriber-service (entities, register/login, JWT issuing, its own DB, tests).
