# Architecture

## Overview

OutageWatch is a Java 17+ / Spring Boot 3.x / Spring Cloud Gateway microservices
system. Each service owns its own database; there is **no cross-service table
access**. Communication happens via a synchronous REST call (OpenFeign) and an
asynchronous RabbitMQ event.

## Services & data ownership

```
+-------------------+      +------------------+      +------------------+
| subscriber_db    |      |  report_db       |      |  insights_db     |
| (user + area)    |      |  (outage reports|      |  (confirmed       |
|                   |      |   + report log) |      |   outages only)   |
+-------------------+      +------------------+      +------------------+
        ^                         ^                         ^
        |                         |                         |
subscriber-service         report-service             insights-service
```

- `subscriber_db`: `users` table (id, email, password_hash, area).
- `report_db`: `reports` table (id, reporter_id, type, area, reported_at).
- `insights_db`: `outages` table (id, area, type, started_at, status, resolved_at).
  Derived data — not shared with report DB.

## Sync flow — report submission

```
report-service
    POST /reports (type, area, timestamp)
        └── OpenFeign GET /subscribers/{reporterId} → subscriber-service
             (circuit breaker + timeout + fallback on subscriber-service outage)
        └── if available → reporter's area becomes the report's area
        └── if fallback → use area from request, verified=false
        └── persist report to report_db
        └── publish ReportSubmitted → RabbitMQ
```

Feign fallback: when `subscriber-service` is unreachable, Resilience4j
circuit opens and the fallback accepts the report with
`verified = false`, flagging it so insights ignores it until it is verified.

## Async flow — outage confirmation

```
RabbitMQ (durable queue: report.submitted → exchange: outage.events)
    ↑ publisher: report-service (publisher confirms to exchange)
    ↓ consumer: insights-service (consumer on same exchange)

insights-service:
    1. receives ReportSubmitted
    2. counts distinct reporters per area+type in rolling window (15 min)
    3. if distinct count >= OUTAGE_THRESHOLD (5) → create outage (status=ACTIVE)
    4. publish OutageConfirmed → exchange outage.events
    5. insights-service (or another subscriber) logs mock notification

outage auto-resolve:
    scheduler: every minute, check active outages with no reports in last 30 min
    → status=RESOLVED
```

## Resilience

- Circuit breaker: report-service → subscriber-service (`CB`, timeout, fallback).
- Broker durability: RabbitMQ durable queue (`durable=true`, persistent messages).
- Consumer catch-up: on restart, insights re-processes un-acked messages (durable queue).

## Event payload sketches

```json
// ReportSubmitted
{
  "reportId": "uuid",
  "reporterId": "uuid",
  "type": "POWER",
  "area": "Koramangala",
  "reportedAt": "2026-11-21T10:00:00Z"
}

// OutageConfirmed
{
  "outageId": "uuid",
  "area": "Koramangala",
  "type": "POWER",
  "confirmedAt": "2026-11-21T10:03:00Z",
  "contributingReports": 5
}
```

## Sequence diagrams (Mermaid)

### Report submission

```mermaid
sequenceDiagram
    participant C as Resident/Client
    participant GW as api-gateway
    participant RP as report-service
    participant SUB as subscriber-service
    participant MQ as RabbitMQ

    C->>GW: POST /reports (JWT, report)
    GW->>RP: forward (X-User-Id, X-User-Area)
    RP->>SUB: GET /subscribers/{reporterId} (OpenFeign)
    alt subscriber available
        SUB-->>RP: 200 {area}
        RP->>RP: verified = true, use reporter's area
    else subscriber down (fallback)
        RP->>RP: CB fallback → verified = false, use request area
    end
    RP->>RP: persist report (report_db)
    RP->>MQ: publish ReportSubmitted (durable)
```

### Outage confirmation

```mermaid
sequenceDiagram
    participant RS as report-service
    participant MQ as RabbitMQ
    participant INS as insights-service
    participant NOT as MockNotification

    RS->>MQ: ReportSubmitted
    MQ->>INS: consume (idempotent)
    INS->>INS: count distinct reporters in window
    alt count >= N (5)
        INS->>INS: upsert outage (ACTIVE)
        INS->>MQ: publish OutageConfirmed
        INS->>NOT: log mock notification
    else count < N
        INS->>INS: ignore
    end
```

## Deployment topology

```
Client → :8080 api-gateway → services
                            ↓
                     :5672 RabbitMQ
                     :5432 Postgres (3 DBs)
```

Only the gateway publishes a port to the host (in the final compose setup).
Services call each other over the internal Docker network by container name.
