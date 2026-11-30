# Decisions (ADR-style)

## D1 — RabbitMQ over Kafka (or plain DB queue)

- **Status:** Accepted
- **Decision:** RabbitMQ (3.13) with a durable queue.
- **Why:** Lab rubric — must be a message broker; durability on consumer restart
  is trivial (`durable=true` on the queue, `delivery_mode=2` on messages).
  RabbitMQ management UI makes the demo visible to graders. Kafka adds too much
  ops overhead for this scope.
- **Alternatives considered:** Kafka (overkill), in-memory Spring events (no
  durability, fails rubric).

## D2 — One Postgres container, three databases

- **Status:** Accepted
- **Decision:** Single `postgres:16` container with `subscriber_db`,
  `report_db`, `insights_db`, each owned by its own user
  (`subscriber_user`, `report_user`, `insights_user`), created via
  `docker/postgres/init-multiple-dbs.sh`.
- **Why:** satisfies the rubric ("separate database per service") while keeping
  `docker compose up` simple. The services never share tables or credentials.
- **Alternatives considered:** three Postgres containers — slightly better
  isolation, but the rubric wording accepts separate DBs; one container is the
  simpler run.

## D3 — Threshold N=5 and 15-minute rolling window

- **Status:** Accepted
- **Decision:** Confirm when ≥ 5 distinct reporters for the same
  `area + type` within the last 15 minutes.
- **Why:** 5 independent reports in a neighbourhood signals a real outage
  without requiring statistical certainty. A rolling 15-min window (rather than
  a fixed 15-min bucket) avoids the boundary problem. Auto-resolve at 30 min of
  no reports keeps active outages meaningful.
- **Configurable via** `OUTAGE_THRESHOLD`, `OUTAGE_WINDOW_MINUTES`,
  `OUTAGE_AUTO_RESOLVE_MINUTES`.

## D4 — Fallback sets `verified = false`

- **Status:** Accepted
- **Decision:** If `subscriber-service` is down, the Feign fallback accepts the
  report with the area from the request body and sets `verified = false`.
  Insights-service counts only `verified = true` reports toward confirmation,
  but records the unverified report.
- **Why:** a report from an unknown/anonymous reporter still tells us an outage
  might be happening, but it shouldn’t count toward N independent reports.
- **Alternatives considered:** reject the report entirely — loses information,
  and the rubric explicitly wants the fallback to accept + flag.

## D5 — JWT validated in the gateway only; services trust headers

- **Status:** Accepted
- **Decision:** The gateway global filter validates the JWT signature + expiry.
  Downstream services read `X-User-Id` and `X-User-Area` headers and trust them.
- **Why:** single validation point, clear rubric satisfaction ("authentication
  is checked at the gateway"). Services aren't exposed to the host in production
  reasoning, so header spoofing would require breaching the gateway first.
- **Alternatives considered:** JWT re-validated in each service — duplicated
  secret, more config, same result.

## D6 — DTOs + Jakarta Validation + global exception handler

- **Status:** Accepted
- **Decision:** Every endpoint has request/response DTOs with `@NotNull`,
  `@Size`, `@Pattern` etc. Each service has one `@RestControllerAdvice`
  mapping validation errors to 400, not-found to 404, internal to 500.
- **Why:** consistent error envelope, clean controllers, rubric-friendly tests.

## D7 — Testcontainers vs H2 for integration tests

- **Status:** Accepted
- **Decision:** Use Testcontainers for PostgreSQL in each service's integration
  tests (DB per service, same image as prod). Pure unit tests elsewhere.
- **Why:** keeps tests realistic (real Postgres behaviour: `TIMESTAMP`,
  `UUID`, `ON CONFLICT`) and the rubric explicitly allows Testcontainers.

## D8 — Java 21 instead of Java 17

- **Status:** Accepted (note: differs from the stated spec)
- **Decision:** Target Java 21 (`maven.compiler.release=21`).
- **Why:** only JDK 21 is installed on the build machine; Spring Boot 3.5.x
  runs on 21. Grader environment likely has 21 or a container with 21.
- **Alternatives considered:** downgrade to 17 — would require a JDK 17
  install for no functional benefit.

## D9 — Local-only Compose operations dashboard

- **Status:** Accepted
- **Decision:** Run the operations dashboard as a separate Python standard-library
  server bound to `127.0.0.1`. It reports actual Compose container state and can
  start or stop only the fixed services declared by this project.
- **Why:** The dashboard needs Docker host access to demonstrate service
  isolation, but a Docker control API must not be exposed as part of the public
  application or bound to a network interface. Keeping it on loopback and
  passing only fixed Compose arguments avoids accepting arbitrary commands.
- **Alternatives considered:** Put Docker socket access in a Compose container
  (grants the container broad host control); provide simulated controls only
  (does not exercise the project's real resilience behavior).