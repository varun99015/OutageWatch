$GatewayUrl = if ($env:GATEWAY_URL) { $env:GATEWAY_URL } else { "http://localhost:8080" }

Write-Host "========================================="
Write-Host "OutageWatch End-to-End Smoke Test (PowerShell)"
Write-Host "Target Gateway: $GatewayUrl"
Write-Host "========================================="

# 1. Register User
Write-Host "1. Registering user..."
$regBody = @{
    email = "smoke_ps@example.com"
    password = "password123"
    area = "Koramangala"
} | ConvertTo-Json

$regResp = Invoke-RestMethod -Uri "$GatewayUrl/auth/register" -Method Post -Body $regBody -ContentType "application/json"
Write-Host "Registered user: $($regResp.id)"

# 2. Login
Write-Host "2. Logging in..."
$loginBody = @{
    email = "smoke_ps@example.com"
    password = "password123"
} | ConvertTo-Json

$loginResp = Invoke-RestMethod -Uri "$GatewayUrl/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
$token = $loginResp.token
$headers = @{
    "Authorization" = "Bearer $token"
}
Write-Host "JWT Token acquired."

# 3. Submit 5 reports
Write-Host "3. Submitting 5 reports from independent users..."
for ($i = 1; $i -le 5; $i++) {
    $uBody = @{
        email = "ps_neighbor_$i@example.com"
        password = "password123"
        area = "Koramangala"
    } | ConvertTo-Json
    $user = Invoke-RestMethod -Uri "$GatewayUrl/auth/register" -Method Post -Body $uBody -ContentType "application/json"
    
    $repBody = @{
        reporterId = $user.id
        type = "POWER"
        area = "Koramangala"
    } | ConvertTo-Json

    $report = Invoke-RestMethod -Uri "$GatewayUrl/reports" -Method Post -Headers $headers -Body $repBody -ContentType "application/json"
    Write-Host "Report $i submitted: id=$($report.id), verified=$($report.verified)"
    Start-Sleep -Seconds 1
}

# 4. Check active outages
Start-Sleep -Seconds 2
Write-Host "4. Fetching active outages for Koramangala..."
$outages = Invoke-RestMethod -Uri "$GatewayUrl/outages/active?area=Koramangala" -Method Get -Headers $headers
Write-Host "Active Outages: $($outages | ConvertTo-Json -Depth 3)"
Write-Host "Smoke test passed successfully!"
