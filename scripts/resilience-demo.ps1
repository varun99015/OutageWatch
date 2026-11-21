$GatewayUrl = if ($env:GATEWAY_URL) { $env:GATEWAY_URL } else { "http://localhost:8080" }

Write-Host "=========================================================="
Write-Host "OutageWatch Resilience Demo (PowerShell)"
Write-Host "Target Gateway: $GatewayUrl"
Write-Host "=========================================================="

# Authenticate
Write-Host "--- STEP 1: Authenticate ---"
$regBody = @{
    email = "resilience_demo@example.com"
    password = "password123"
    area = "Koramangala"
} | ConvertTo-Json

try {
    Invoke-RestMethod -Uri "$GatewayUrl/auth/register" -Method Post -Body $regBody -ContentType "application/json" | Out-Null
} catch {}

$loginBody = @{
    email = "resilience_demo@example.com"
    password = "password123"
} | ConvertTo-Json

$login = Invoke-RestMethod -Uri "$GatewayUrl/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
$token = $login.token
$headers = @{ "Authorization" = "Bearer $token" }
Write-Host "Authenticated. Bearer token acquired."

# SCENARIO A
Write-Host ""
Write-Host "--- SCENARIO A: insights-service down ---"
Write-Host "1. Stopping insights-service container..."
docker compose stop insights-service

Write-Host "2. Submitting report while insights-service is stopped..."
$reportA = @{
    reporterId = "00000000-0000-0000-0000-000000000001"
    type = "POWER"
    area = "Indiranagar"
} | ConvertTo-Json

$resA = Invoke-RestMethod -Uri "$GatewayUrl/reports" -Method Post -Headers $headers -Body $reportA -ContentType "application/json"
Write-Host "Report accepted while consumer down: id=$($resA.id), verified=$($resA.verified)"

Write-Host "3. Restarting insights-service..."
docker compose start insights-service
Start-Sleep -Seconds 5
docker compose logs --tail=10 insights-service

# SCENARIO B
Write-Host ""
Write-Host "--- SCENARIO B: subscriber-service down ---"
Write-Host "1. Stopping subscriber-service container..."
docker compose stop subscriber-service

Write-Host "2. Submitting report while subscriber-service is stopped (testing Circuit Breaker fallback)..."
$reportB = @{
    reporterId = "00000000-0000-0000-0000-000000000002"
    type = "WATER"
    area = "Whitefield"
} | ConvertTo-Json

$resB = Invoke-RestMethod -Uri "$GatewayUrl/reports" -Method Post -Headers $headers -Body $reportB -ContentType "application/json"
Write-Host "Report accepted via fallback: id=$($resB.id), verified=$($resB.verified), area=$($resB.area)"

Write-Host "3. Restarting subscriber-service..."
docker compose start subscriber-service
Write-Host "Resilience demo completed."
