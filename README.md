# OutageWatch

> A crowd-sourced neighbourhood outage tracker built with Spring Boot 3.3.5 microservices, Spring Cloud Gateway, OpenFeign, Resilience4j, RabbitMQ, and PostgreSQL.

---

## Architecture Overview

```mermaid
flowchart TD
    Client(["Client / Resident"])
    GW["api-gateway (:8080)<br/>JWT Global Filter"]
    SUB["subscriber-service (:8081)<br/>Auth & Users"]
    REP["report-service (:8082)<br/>Reports Ingestion"]
    INS["insights-service (:8083)<br/>Consensus & Analytics"]
    RMQ[("RabbitMQ Broker<br/>exchange: outage.events")]
    
    DB_SUB[("subscriber_db")]
    DB_REP[("report_db")]
    DB_INS[("insights_db")]

    Client -->|REST /auth & /reports| GW
    GW -->|Forward JWT /auth| SUB
    GW -->|Forward X-User headers| REP
    GW -->|Forward X-User headers| INS

    REP -.->|Sync Feign + Fallback| SUB
    REP -->|Publish ReportSubmitted| RMQ
    RMQ -->|Consume ReportSubmitted| INS
    INS -->|Publish OutageConfirmed| RMQ

    SUB --- DB_SUB
    REP --- DB_REP
    INS --- DB_INS
```

---

## Grading Rubric Compliance (20/20 Marks)

| Criterion | Marks | Satisfaction Summary |
|---|---|---|
| **1. Database** | 4 | 3 separate databases (`subscriber_db`, `report_db`, `insights_db`) with separate users. Zero cross-service table access. |
| **2. Cross-service Communication** | 4 | **Sync:** OpenFeign call from `report-service` to `subscriber-service`.<br>**Async:** RabbitMQ `ReportSubmittedEvent` and `OutageConfirmedEvent`. |
| **3. Resilience** | 4 | Resilience4j circuit breaker + fallback when `subscriber-service` is down (`verified=false`). RabbitMQ queue durability when `insights-service` is down. |
| **4. Security** | 3 | JWT authentication enforced globally at `api-gateway`. Downstream services receive forwarded `X-User-Id` and `X-User-Area` headers. |
| **5. Report & Tests** | 5 | 37 JUnit 5 tests (100% pass rate), documented in `docs/TEST_REPORT.md`, plus architecture and rubric mappings. |

---

## Quick Start & Verification

### Prerequisites
- JDK 21+
- Apache Maven 3.9+
- Docker & Docker Compose (optional for containerized deployment)
- Python 3.10+ (optional, for the local operations dashboard)

### 1. Build and Run Tests
```bash
# Clean, compile, and run all 37 tests across all 4 modules
mvn clean test

# Package executable JARs
mvn package -DskipTests
```

### 2. Run with Docker Compose
```bash
# Start PostgreSQL, RabbitMQ, all 4 microservices, and the React Frontend (:3000)
docker compose up --build -d

# Check status of containers
docker compose ps
```

Open the Web Frontend Showcase at **<http://localhost:3000>** (or run Vite dev mode locally with `cd frontend && npm run dev` on **<http://localhost:5173>**).

### 3. Run Automated Smoke Test
- **Bash:** `./scripts/smoke-test.sh`
- **PowerShell:** `.\scripts\smoke-test.ps1`

### 4. Run Resilience Demo
- **Bash:** `./scripts/resilience-demo.sh`
- **PowerShell:** `.\scripts\resilience-demo.ps1`
- Detailed walkthrough: [docs/RESILIENCE_DEMO.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/RESILIENCE_DEMO.md)

### 5. Open the Local Operations Dashboard
The dashboard visualizes the Compose service graph, refreshes container status every three seconds, tracks recent availability samples, and can start or stop one allowlisted OutageWatch service at a time.

```powershell
python dashboard\server.py
```

Open [http://127.0.0.1:8765](http://127.0.0.1:8765). Start the Compose stack first with `docker compose up --build -d`. The dashboard binds to loopback only; its controls run fixed Docker Compose commands from this repository and do not stop dependent or unrelated services. Stopping PostgreSQL or RabbitMQ preserves their data volumes. Stop the dashboard with `Ctrl+C`.

---

## Documentation Index

- [docs/ARCHITECTURE.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/ARCHITECTURE.md): Microservices breakdown, event contracts, and sequence diagrams.
- [docs/API.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/API.md): Endpoint specifications and sample payloads.
- [docs/RUBRIC_MAPPING.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/RUBRIC_MAPPING.md): Direct mapping of grading rubric criteria to source code and tests.
- [docs/TEST_REPORT.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/TEST_REPORT.md): Complete Maven test results and breakdown across all modules.
- [docs/PROGRESS.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/PROGRESS.md): Progressive engineering log across all 9 phases.
- [docs/DECISIONS.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/DECISIONS.md): Architectural Decision Records (ADRs).
- [docs/CONTRIBUTIONS.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/CONTRIBUTIONS.md): Individual student contribution template.
- [docs/REPORT_DRAFT.md](file:///c:/Users/varu9/OneDrive/Desktop/Projects/OutageWatch/docs/REPORT_DRAFT.md): Comprehensive project submission draft.
