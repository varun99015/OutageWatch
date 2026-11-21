# OutageWatch

> Crowd-sourced neighbourhood outage tracker built for a university microservices lab.

Residents report power/water/internet outages in their area. The system confirms an
outage only when **N independent reports** (default **5**) arrive for the same
`area + type` within a **rolling 15-minute window**. Confirmed outages raise an
`OutageConfirmed` event and a mock notification. Active outages auto-resolve after
30 minutes with no new reports.

## What it demonstrates

| Microservices concept | Where it lives |
|---|---|
| Database-per-service | `subscriber_db`, `report_db`, `insights_db` — no shared tables |
| Sync communication | `report-service` → `subscriber-service` over OpenFeign |
| Async communication | RabbitMQ durable queue `report.submitted` / exchange `outage.events` |
| Resilience | Resilience4j circuit breaker + timeout + fallback; consumer catches up after downtime |
| Security | JWT validated in the API gateway; downstream services trusted, not exposed |
| Testing | JUnit 5 — `@WebMvcTest`, Mockito, pure unit tests, Spring Boot integration tests |

## Architecture

```mermaid
flowchart LR
    Client([Resident / Client]) -->|"HTTPS :8080"| GW[api-gateway<br/>JWT filter]
    GW -->|"/auth/*, /subscribers/*"| SUB[subscriber-service<br/>:8081]
    GW -->|"/reports/*"| REP[report-service<br/>:8082]
    GW -->|"/outages/*"| INS[insights-service<br/>:8083]

    REP -.->|"OpenFeign<br/>GET /subscribers/{id}<br/>(CB + fallback)"| SUB
    REP -->|"publish ReportSubmitted"| MQ[(RabbitMQ<br/>durable)]
    MQ -->|"consume ReportSubmitted"| INS
    INS -->|"publish OutageConfirmed"| MQ

    SUB --- DB1[(subscriber_db)]
    REP --- DB2[(report_db)]
    INS --- DB3[(insights_db)]
```

Only the gateway publishes a host port. All services sit on one Docker network.

## Prerequisites

- Java **21** (LTS)
- Maven **3.9+**
- Docker Desktop with Docker Compose v2
- (Optional) `jq` for the demo scripts

## Quick start

```bash
cp .env.example .env          # then edit secrets if you like
mvn clean verify              # build + run the full test suite
docker compose up --build -d  # start postgres, rabbitmq and all four services
docker compose ps             # wait until all healthchecks are healthy
```

The gateway is available at `http://localhost:8080`.

- RabbitMQ management UI: <http://localhost:15672> (`guest` / `guest`)
- Actuator health for each service is on its internal container port only.

## API summary

All requests go through the gateway. Only `/auth/**` is public; everything else
needs `Authorization: Bearer <jwt>`.

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/auth/register` | public | Register a subscriber (returns JWT) |
| POST | `/auth/login` | public | Log in (returns JWT) |
| GET | `/subscribers/{id}` | JWT | Look up a subscriber |
| POST | `/reports` | JWT | Submit an outage report |
| GET | `/reports` | JWT | List reports (optionally `?area=` / `?type=`) |
| GET | `/outages/active` | JWT | List active outages (`?area=`) |
| GET | `/outages/{id}` | JWT | Outage detail incl. contributing reports |

Full request/response bodies: [docs/API.md](docs/API.md).

## Demo

```bash
./scripts/demo-smoke.sh         # happy path: register, report x5, watch it confirm
./scripts/resilience-demo.sh    # both outage scenarios, step by step
```

See [docs/RESILIENCE_DEMO.md](docs/RESILIENCE_DEMO.md) for the narrated walkthrough.

## Repository layout

```
outagewatch/
├── pom.xml                    # parent POM (modules + dependency management)
├── docker-compose.yml         # postgres, rabbitmq, 4 services
├── .env.example
├── docs/                      # all project documentation
├── scripts/                   # demo + smoke scripts
├── docker/postgres/           # multiple-database init script
├── api-gateway/               # Spring Cloud Gateway + JWT filter
├── subscriber-service/        # registration, login, JWT issuing
├── report-service/            # reports, Feign call, RabbitMQ publisher
└── insights-service/          # threshold logic, active outages, scheduler
```

## Documentation

| Doc | Contents |
|---|---|
| [docs/PROGRESS.md](docs/PROGRESS.md) | Phase log — what was done when |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Components, data ownership, sync/async flows, sequence diagrams |
| [docs/API.md](docs/API.md) | Every endpoint, example bodies, auth rules |
| [docs/DECISIONS.md](docs/DECISIONS.md) | ADR-style records of the notable choices |
| [docs/RESILIENCE_DEMO.md](docs/RESILIENCE_DEMO.md) | Runnable resilience walkthrough |
| [docs/TEST_REPORT.md](docs/TEST_REPORT.md) | Test classes + real Surefire results |
| [docs/RUBRIC_MAPPING.md](docs/RUBRIC_MAPPING.md) | Rubric criterion → evidence |
| [docs/CONTRIBUTIONS.md](docs/CONTRIBUTIONS.md) | Per-member contribution template |
| [docs/REPORT_DRAFT.md](docs/REPORT_DRAFT.md) | Submission-ready report draft |
