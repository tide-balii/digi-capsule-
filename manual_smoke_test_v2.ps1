$ErrorActionPreference = "Stop"

Write-Host "Starting Smoke Test..."

# A) Register + login
Write-Host "A) Registering and Logging in..."
$base="http://localhost:8080"
$email="mvp"+(Get-Random)+"@test.com"
$pw="Password123!"

$reg = Invoke-RestMethod -Method Post "$base/api/v1/auth/register" -ContentType "application/json" -Body (@{email=$email; password=$pw} | ConvertTo-Json)
Write-Host "Registered user: $email"
$token=$reg.accessToken
$hdr=@{Authorization="Bearer $token"}
Write-Host "Token received."

# B) Create capsule (unlock time in future)
Write-Host "B) Creating capsule..."
$unlock=(Get-Date).ToUniversalTime().AddHours(2).ToString("o")
$cap = Invoke-RestMethod -Method Post "$base/api/v1/capsules" -Headers $hdr -ContentType "application/json" -Body (@{title="MVP Capsule"; bodyText="Hello from MVP"; unlockAtUtc=$unlock} | ConvertTo-Json)
$capId=$cap.id
Write-Host "Capsule created with ID: $capId"

# C) Request pre-signed upload URL
Write-Host "C) Requesting pre-signed upload URL..."
"hello mvp" | Out-File -Encoding ascii .\hello.txt
$size=(Get-Item .\hello.txt).Length
$pre = Invoke-RestMethod -Method Post "$base/api/v1/capsules/$capId/attachments/presign-upload" -Headers $hdr -ContentType "application/json" -Body (@{filename="hello.txt"; mimeType="text/plain"; sizeBytes=$size} | ConvertTo-Json)
$uploadUrl=$pre.uploadUrl
Write-Host "Upload URL received."

# D) Upload directly to MinIO via PUT
Write-Host "D) Uploading file to MinIO..."
Invoke-WebRequest -Method Put -Uri $uploadUrl -InFile .\hello.txt -ContentType "text/plain"
Write-Host "Upload complete."

# E) Capsule detail includes attachment metadata
Write-Host "E) Verifying capsule details..."
$capDetail = Invoke-RestMethod -Method Get "$base/api/v1/capsules/$capId" -Headers $hdr
if ($capDetail.attachments.Count -gt 0) {
    Write-Host "Attachments found: $($capDetail.attachments.originalFilename)"
} else {
    Write-Error "No attachments found!"
}

# F) Create one-time unlock link
Write-Host "F) Creating one-time unlock link..."
$link = Invoke-RestMethod -Method Post "$base/api/v1/capsules/$capId/unlock-link" -Headers $hdr -ContentType "application/json" -Body (@{} | ConvertTo-Json)
Write-Host "Unlock link: $($link.url)"

# G) Redeem unlock link once, then fail second time
Write-Host "G) Testing unlock link redemption..."
$unlocked1 = Invoke-RestMethod -Method Get $link.url
Write-Host "First redemption successful. Capsule title: $($unlocked1.title)"

Write-Host "Attempting second redemption (should fail)..."
try {
    Invoke-RestMethod -Method Get $link.url
    Write-Error "Second redemption should have failed but succeeded!"
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    Write-Host "Second redemption failed as expected with status: $statusCode"
    if ($statusCode -eq 410) {
        Write-Host "SUCCESS: Status 410 Gone confirmed."
    } else {
        Write-Error "Expected 410 but got $statusCode"
    }
}

Write-Host "Smoke Test Completed Successfully!"
