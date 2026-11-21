# Resilience Demo Walkthrough

This document outlines the step-by-step procedures to demonstrate system resilience in OutageWatch.

You can execute the automated scripts:
- **Bash (Linux/macOS):** `./scripts/resilience-demo.sh`
- **PowerShell (Windows):** `.\scripts\resilience-demo.ps1`

Or perform the manual walkthrough below.

---

## Scenario A — `insights-service` is Down

**Objective:** Prove that reports are still accepted when the insights analysis engine is offline, events queue reliably in RabbitMQ, and the consumer catches up upon restart.

### Steps:

1. **Ensure all containers are running:**
   ```bash
   docker compose up -d
   ```

2. **Obtain an authentication token:**
   ```bash
   curl -s -X POST http://localhost:8080/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"resident@example.com","password":"password123"}'
   ```
   *(Save the returned token as `$TOKEN`)*

3. **Stop `insights-service`:**
   ```bash
   docker compose stop insights-service
   ```

4. **Submit 5 reports while the insights service is stopped:**
   ```bash
   for i in {1..5}; do
     curl -i -X POST http://localhost:8080/reports \
       -H "Authorization: Bearer $TOKEN" \
       -H "Content-Type: application/json" \
       -d "{\"reporterId\":\"00000000-0000-0000-0000-00000000000$i\",\"type\":\"POWER\",\"area\":\"Koramangala\"}"
     sleep 1
   done
   ```
   **Expected Result:** Every report receives `HTTP 201 Created`. The reports are saved in `report_db`, and events are safely stored in RabbitMQ queue `report.submitted`.
   You can verify message queue depth at <http://localhost:15672> (guest / guest).

5. **Restart `insights-service`:**
   ```bash
   docker compose start insights-service
   ```
   **Expected Result:** As soon as `insights-service` boots, its `@RabbitListener` consumes all 5 buffered messages from the queue, triggers outage confirmation at N=5, logs `[MOCK NOTIFICATION] Outage CONFIRMED`, and creates an `ACTIVE` outage.

---

## Scenario B — `subscriber-service` is Down

**Objective:** Prove that when `subscriber-service` crashes, Resilience4j Circuit Breaker fallback in `report-service` catches the failure, accepts the report with `verified=false`, and avoids cascading failure.

### Steps:

1. **Stop `subscriber-service`:**
   ```bash
   docker compose stop subscriber-service
   ```

2. **Submit an outage report:**
   ```bash
   curl -i -X POST http://localhost:8080/reports \
     -H "Authorization: Bearer $TOKEN" \
     -H "Content-Type: application/json" \
     -d '{"reporterId":"00000000-0000-0000-0000-000000000009","type":"WATER","area":"Indiranagar"}'
   ```

3. **Expected Output (`201 Created` with fallback flag):**
   ```json
   {
     "id": "...",
     "reporterId": "00000000-0000-0000-0000-000000000009",
     "type": "WATER",
     "area": "Indiranagar",
     "reportedAt": "...",
     "verified": false
   }
   ```
   **Evidence:** The request succeeded despite the dependency being offline. Notice `"verified": false` and the area set directly from the user request payload.

4. **Restart `subscriber-service`:**
   ```bash
   docker compose start subscriber-service
   ```
   Once restarted, subsequent calls will verify the reporter and set `"verified": true`.
