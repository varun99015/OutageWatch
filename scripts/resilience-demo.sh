#!/usr/bin/env bash
set -e

GATEWAY_URL=${GATEWAY_URL:-"http://localhost:8080"}
echo "=========================================================="
echo "OutageWatch Resilience Demo Script"
echo "Target Gateway: $GATEWAY_URL"
echo "=========================================================="

echo "--- STEP 1: Authenticate ---"
LOGIN_RESP=$(curl -s -X POST "$GATEWAY_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"smoke_user@example.com","password":"password123"}')
TOKEN=$(echo "$LOGIN_RESP" | grep -o '"token":"[^"]*' | grep -o '[^"]*$')
if [ -z "$TOKEN" ]; then
  echo "Registering initial user first..."
  curl -s -X POST "$GATEWAY_URL/auth/register" \
    -H "Content-Type: application/json" \
    -d '{"email":"smoke_user@example.com","password":"password123","area":"Koramangala"}'
  LOGIN_RESP=$(curl -s -X POST "$GATEWAY_URL/auth/login" \
    -H "Content-Type: application/json" \
    -d '{"email":"smoke_user@example.com","password":"password123"}')
  TOKEN=$(echo "$LOGIN_RESP" | grep -o '"token":"[^"]*' | grep -o '[^"]*$')
fi
echo "Authenticated. Token acquired."

echo ""
echo "--- SCENARIO A: insights-service down ---"
echo "1. Stopping insights-service container..."
docker compose stop insights-service

echo "2. Submitting report while insights-service is DOWN..."
REPORTER_ID="00000000-0000-0000-0000-000000000001"
REPORT_RESP=$(curl -s -X POST "$GATEWAY_URL/reports" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"reporterId\":\"$REPORTER_ID\",\"type\":\"WATER\",\"area\":\"Indiranagar\"}")
echo "Response (Report accepted and queued): $REPORT_RESP"

echo "3. Restarting insights-service..."
docker compose start insights-service
echo "Waiting for insights-service to consume queued messages..."
sleep 5
echo "Insights service logs:"
docker compose logs --tail=10 insights-service

echo ""
echo "--- SCENARIO B: subscriber-service down ---"
echo "1. Stopping subscriber-service container..."
docker compose stop subscriber-service

echo "2. Submitting report while subscriber-service is DOWN..."
FALLBACK_RESP=$(curl -s -X POST "$GATEWAY_URL/reports" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"reporterId":"00000000-0000-0000-0000-000000000002","type":"INTERNET","area":"Whitefield"}')
echo "Response (Expected verified=false from circuit breaker fallback):"
echo "$FALLBACK_RESP"

echo "3. Restarting subscriber-service..."
docker compose start subscriber-service
echo "Resilience demo finished."
