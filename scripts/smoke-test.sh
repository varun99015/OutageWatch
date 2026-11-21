#!/usr/bin/env bash
set -e

GATEWAY_URL=${GATEWAY_URL:-"http://localhost:8080"}
echo "========================================="
echo "OutageWatch End-to-End Smoke Test"
echo "Target Gateway: $GATEWAY_URL"
echo "========================================="

echo "1. Registering user..."
REG_RESP=$(curl -s -X POST "$GATEWAY_URL/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"email":"smoke_user@example.com","password":"password123","area":"Koramangala"}')
echo "Register Response: $REG_RESP"

echo "2. Logging in to acquire JWT..."
LOGIN_RESP=$(curl -s -X POST "$GATEWAY_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"smoke_user@example.com","password":"password123"}')
TOKEN=$(echo "$LOGIN_RESP" | grep -o '"token":"[^"]*' | grep -o '[^"]*$')
USER_ID=$(echo "$LOGIN_RESP" | grep -o '"userId":"[^"]*' | grep -o '[^"]*$')
echo "Obtained JWT token for User ID: $USER_ID"

echo "3. Submitting 5 reports from distinct simulated users to trigger outage confirmation..."
for i in {1..5}; do
  SUB_RESP=$(curl -s -X POST "$GATEWAY_URL/auth/register" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"resident_$i@example.com\",\"password\":\"password123\",\"area\":\"Koramangala\"}")
  REPORTER_ID=$(echo "$SUB_RESP" | grep -o '"id":"[^"]*' | grep -o '[^"]*$')
  
  REPORT_RESP=$(curl -s -X POST "$GATEWAY_URL/reports" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{\"reporterId\":\"$REPORTER_ID\",\"type\":\"POWER\",\"area\":\"Koramangala\"}")
  echo "Submitted report $i: $REPORT_RESP"
  sleep 1
done

echo "4. Checking active outages..."
sleep 2
OUTAGES=$(curl -s -X GET "$GATEWAY_URL/outages/active?area=Koramangala" \
  -H "Authorization: Bearer $TOKEN")
echo "Active Outages: $OUTAGES"

echo "Smoke test complete!"
