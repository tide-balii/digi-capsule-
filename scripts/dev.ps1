$ErrorActionPreference = "Stop"

# Setup environment for this session
# Tries to find Java 21 if not set
if (-not $env:JAVA_HOME -or (java -version 2>&1 | Select-String "version" | Select-String "21") -eq $null) {
    $potentialPaths = @(
        "C:\Program Files\Java\jdk-21*",
        "C:\Program Files\Zulu\zulu-21*",
        "C:\Program Files\Eclipse Adoptium\jdk-21*"
    )
    foreach ($path in $potentialPaths) {
        $found = Get-Item $path -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) {
            $env:JAVA_HOME = $found.FullName
            $env:Path = "$($found.FullName)\bin;$env:Path"
            Write-Host "Set JAVA_HOME to $($found.FullName)" -ForegroundColor Cyan
            break
        }
    }
}

# Run Doctor
Write-Host "Checking Environment..." -ForegroundColor Cyan
.\scripts\doctor.ps1
if ($LASTEXITCODE -ne 0) {
    Write-Host "Doctor failed. Fix issues above." -ForegroundColor Red
    # Continue? Maybe not if strict. But prompt says "run doctor first, then boot".
    # If doctor fails heavily, we might want to stop. But user said "run doctor first, then boot...".
    # I'll add a pause or warning.
    Write-Warning "Doctor reported issues. Attempting to proceed..."
}

# Start Docker Services
Write-Host "`nStarting Infrastructure..." -ForegroundColor Cyan
docker compose -f infra/docker-compose.yml up -d
if ($LASTEXITCODE -ne 0) { Write-Error "Docker Compose failed"; exit 1 }

# Wait for DB
Write-Host "Waiting for Database..." -ForegroundColor Cyan
Start-Sleep -Seconds 5
# Optional: Loop check port 5433
$retries = 10
while ($retries -gt 0) {
    $conn = Test-NetConnection -ComputerName localhost -Port 5433 -WarningAction SilentlyContinue
    if ($conn.TcpTestSucceeded) {
        Write-Host "Database is listening on 5433." -ForegroundColor Green
        break
    }
    Write-Host "Waiting for DB (5433)..." -ForegroundColor DarkGray
    Start-Sleep -Seconds 2
    $retries--
}

# Build and Start Backend
Write-Host "`nBuilding Backend..." -ForegroundColor Cyan
Push-Location backend/api
cmd /c "mvn -DskipTests clean package"
if ($LASTEXITCODE -ne 0) { Write-Error "Backend build failed. Ensure Maven 3.9+ is installed and on PATH."; exit 1 }

# Start Backend in Background
Write-Host "`nStarting Backend..." -ForegroundColor Cyan
$backendProcess = Start-Process -FilePath "cmd" -ArgumentList "/c mvn spring-boot:run -DskipTests" -PassThru
Write-Host "Backend started with PID $($backendProcess.Id). API: http://localhost:8080" -ForegroundColor Green
Pop-Location

# Start Frontend
Write-Host "`nStarting Frontend..." -ForegroundColor Cyan
Push-Location frontend
if (-not (Test-Path "node_modules")) {
    Write-Host "Installing dependencies..."
    npm install
}
Write-Host "Starting Frontend Dev Server..."
npm run dev
