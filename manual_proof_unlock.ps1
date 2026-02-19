$baseUrl = "http://localhost:8080/api/v1"
$rand = Get-Random -Maximum 10000
$email = "unlock${rand}@example.com"

# 1. Register and Login
Write-Host "--- 1. Register and Login ($email) ---"
$regBody = @{
    email = $email
    password = "password123"
} | ConvertTo-Json
$auth = Invoke-RestMethod -Uri "$baseUrl/auth/register" -Method Post -ContentType "application/json" -Body $regBody
$token = $auth.accessToken
Write-Host "Token obtained"

# 2. Create Capsule
Write-Host "`n--- 2. Create Capsule ---"
$capBody = @{
    title = "Secret Unlock Capsule"
    bodyText = "This message creates a one-time link."
    unlockAtUtc = (Get-Date).ToUniversalTime().AddDays(1).ToString("yyyy-MM-ddTHH:mm:ssZ")
} | ConvertTo-Json
$capsule = Invoke-RestMethod -Uri "$baseUrl/capsules" -Method Post -ContentType "application/json" -Headers @{Authorization="Bearer $token"} -Body $capBody
$capsuleId = $capsule.id
Write-Host "Capsule created: $capsuleId"

# 3. Create Unlock Link
Write-Host "`n--- 3. Create Unlock Link ---"
$linkBody = @{
    recipientEmail = "friend@example.com"
    ttlHours = 24
} | ConvertTo-Json
$linkResp = Invoke-RestMethod -Uri "$baseUrl/capsules/$capsuleId/unlock-link" -Method Post -ContentType "application/json" -Headers @{Authorization="Bearer $token"} -Body $linkBody
$unlockUrl = $linkResp.url
Write-Host "Unlock URL: $unlockUrl"

# 4. Redeem Unlock Link (First Time)
Write-Host "`n--- 4. Redeem Unlock Link (First Time) ---"
try {
    $redeem1 = Invoke-RestMethod -Uri $unlockUrl -Method Get
    Write-Host "Redemption Successful!"
    Write-Host "Title: $($redeem1.title)"
} catch {
    Write-Host "Redemption Failed: $_"
}

# 5. Redeem Unlock Link (Second Time - Should Fail)
Write-Host "`n--- 5. Redeem Unlock Link (Second Time) ---"
try {
    Invoke-RestMethod -Uri $unlockUrl -Method Get
    Write-Host "Error: Second redemption succeeded (unexpected)"
} catch {
    if ($_.Exception.Response.StatusCode -eq [System.Net.HttpStatusCode]::Gone) {
        Write-Host "Success: Second redemption failed with 410 Gone as expected."
    } else {
        Write-Host "Failed with unexpected status: $($_.Exception.Response.StatusCode)"
    }
}
