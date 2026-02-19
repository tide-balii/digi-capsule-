$email = "debug_user_$(Get-Random)@example.com"
$password = "password123"

Write-Host "1. Registering User: $email" -ForegroundColor Cyan
try {
    $regResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/auth/register" -Method Post -ContentType "application/json" -Body (@{
        email = $email
        password = $password
        firstName = "Debug"
        lastName = "User"
    } | ConvertTo-Json) -ErrorAction Stop
    Write-Host "Register Success: $($regResponse.StatusCode)" -ForegroundColor Green
} catch {
    Write-Host "Register Failed: $_" -ForegroundColor Red
    exit 1
}

Write-Host "`n2. Attempting Login: $email" -ForegroundColor Cyan
try {
    $loginResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -ContentType "application/json" -Body (@{
        email = $email
        password = $password
    } | ConvertTo-Json) -ErrorAction Stop
    Write-Host "Login Success: $($loginResponse.StatusCode)" -ForegroundColor Green
} catch {
    Write-Host "Login Failed: $_" -ForegroundColor Red
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader $_.Exception.Response.GetResponseStream()
        $body = $reader.ReadToEnd()
        Write-Host "Response Body: $body" -ForegroundColor Yellow
    }
}
