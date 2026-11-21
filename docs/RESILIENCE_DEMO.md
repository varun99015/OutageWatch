# Resilience Demo

> Step-by-step commands and expected output for both resilience scenarios.

---

## Scenario A — insights-service down, reports still accepted

```bash
# 1. Start everything
docker compose up -d
docker compose ps

# 2. Register & login a user
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret","area":"Koramangala"}'

curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret"}'

# 3. Stop insights-service
docker compose stop insights-service

# 4. Submit 5 reports (simulate 5 neighbours)
for i in {1..5}; do
  curl -X POST http://localhost:8080/reports \
    -H "Authorization: Bearer <TOKEN>" \
    -H "Content-Type: application/json" \
    -d "{\"reporterId\":\"<USER_ID>\",\"type\":\"POWER\",\"area\":\"Koramangala\",\"timestamp\":\"2026-11-21T10:00:${i}0Z\"}"
  sleep 1
done

# Expected: all 5 return 201, events sit in RabbitMQ (check management UI queue depth)

# 5. Restart insights-service
docker compose start insights-service

# Expected: insights catches up, processes 5 messages, confirms outage,
# publishes OutageConfirmed, logs mock notification.
```

---

## Scenario B — subscriber-service down, fallback path

```bash
# 1. Ensure all running
docker compose up -d

# 2. Register user, get token

# 3. Stop subscriber-service
docker compose stop subscriber-service

# 4. Submit a report
curl -X POST http://localhost:8080/reports \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"reporterId":"<USER_ID>","type":"WATER","area":"Indiranagar","timestamp":"2026-11-21T11:00:00Z"}'

# Expected: 201 with "verified": false, area = "Indiranagar" (from request)

# 5. Check that circuit breaker state is OPEN (actuator or log)

# 6. Restart subscriber-service
docker compose start subscriber-service

# 7. Next report should be verified=true again
```

---

## Manual verification steps

- RabbitMQ management UI: <http://localhost:15672> (guest/guest)
- Queue `report.submitted` depth should increase when insights is down.
- Logs: `docker compose logs -f insights-service` should show consumer picking up on restart.