$ErrorActionPreference = "Stop"

function Print-Result {
    param (
        [string]$Name,
        [string]$Status,
        [string]$Message = ""
    )
    if ($Status -eq "PASS") {
        Write-Host "[$Status] $Name $Message" -ForegroundColor Green
    } elseif ($Status -eq "WARN") {
        Write-Host "[$Status] $Name $Message" -ForegroundColor Yellow
    } else {
        Write-Host "[$Status] $Name $Message" -ForegroundColor Red
    }
}

Write-Host "Running Environment Doctor..."
Write-Host "============================="

# 1. Git
try {
    git --version | Out-Null
    Print-Result "Git" "PASS"
} catch {
    Print-Result "Git" "FAIL" "Git is not installed. Fix: Download from https://git-scm.com/downloads"
}

# 2. Docker
try {
    docker info | Out-Null
    Print-Result "Docker" "PASS"
} catch {
    Print-Result "Docker" "FAIL" "Docker is not running or not installed. Fix: Start Docker Desktop."
}

# 3. Node & NPM
try {
    node -v | Out-Null
    Print-Result "Node.js" "PASS"
} catch {
    Print-Result "Node.js" "FAIL" "Node.js is not installed. Fix: winget install OpenJS.NodeJS.LTS"
}

try {
    if (Get-Command npm -ErrorAction SilentlyContinue) {
        npm -v | Out-Null
        Print-Result "NPM" "PASS"
    } elseif (Get-Command npm.cmd -ErrorAction SilentlyContinue) {
        npm.cmd -v | Out-Null
        Print-Result "NPM" "PASS"
    } else {
        throw "NPM not found"
    }
} catch {
    Print-Result "NPM" "FAIL" "NPM is not installed. Fix: winget install OpenJS.NodeJS.LTS"
}

# 4. Java 21
try {
    $javaVer = cmd /c "java -version 2>&1" | Out-String
    if ($javaVer -match "21") {
        Print-Result "Java 21" "PASS"
    } else {
        Print-Result "Java 21" "FAIL" "Found version output: $javaVer. REQUIRED: Java 21. Fix: winget install Azul.Zulu.21.JDK or set JAVA_HOME."
    }
} catch {
    Print-Result "Java 21" "FAIL" "Java is not installed. Fix: winget install Azul.Zulu.21.JDK"
}

# 5. Maven (system install required — no mvnw in this repo)
try {
    $mvnVer = mvn --version 2>&1 | Out-String
    if ($mvnVer -match "Apache Maven") {
        Print-Result "Maven" "PASS" "($($mvnVer -split "`n" | Select-Object -First 1))"
    } else {
        Print-Result "Maven" "FAIL" "Maven not found or unexpected output. Fix: winget install Apache.Maven"
    }
} catch {
    Print-Result "Maven" "FAIL" "Maven is not installed. Fix: winget install Apache.Maven"
}

# 6. Ports
$ports = @{
    3000 = "Frontend";
    8080 = "Backend";
    5433 = "Postgres";
    6379 = "Redis";
    9000 = "MinIO API";
    9001 = "MinIO Console"
}

foreach ($port in $ports.Keys) {
    try {
        $conn = Test-NetConnection -ComputerName localhost -Port $port -WarningAction SilentlyContinue
        if ($conn.TcpTestSucceeded) {
            Print-Result "Port $port ($($ports[$port]))" "WARN" "In use. (If this is the app running, verify health below)"
        } else {
            Print-Result "Port $port ($($ports[$port]))" "PASS" "Free"
        }
    } catch {
        Print-Result "Port $port" "WARN" "Could not check port."
    }
}

# 7. Docker Services
try {
    $composePath = Join-Path $PSScriptRoot "..\infra\docker-compose.yml"
    if (Test-Path $composePath) {
        $services = docker compose -f $composePath ps --format "json" | ConvertFrom-Json
        if ($services) {
            foreach ($svc in $services) {
                $status = $svc.Status
                if ($status -match "Up") {
                     Print-Result "Service $($svc.Service)" "PASS" "($status)"
                } else {
                     Print-Result "Service $($svc.Service)" "FAIL" "($status). Fix: docker compose up -d"
                }
            }
        } else {
             Print-Result "Docker Services" "WARN" "No services running. Fix: docker compose up -d"
        }
    }
} catch {
    Print-Result "Docker Services" "WARN" "Could not check services."
}

# 8. Backend Health
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/actuator/health" -Method Get -ErrorAction Stop
    if ($response.StatusCode -eq 200) {
        Print-Result "Backend Health" "PASS" "Reachable"
    } else {
        Print-Result "Backend Health" "WARN" "Not reachable (Ignore if not started yet). Fix: Check backend logs."
    }
} catch {
    Print-Result "Backend Health" "WARN" "Not reachable (Ignore if not started yet). Fix: Check backend logs."
}

# 9. Frontend Reachable
try {
    $response = Invoke-WebRequest -Uri "http://localhost:3000" -Method Get -ErrorAction Stop
    if ($response.StatusCode -eq 200) {
        Print-Result "Frontend Health" "PASS" "Reachable"
    } else {
        Print-Result "Frontend Health" "WARN" "Not reachable (Ignore if not started yet). Fix: Check frontend logs."
    }
} catch {
    Print-Result "Frontend Health" "WARN" "Not reachable (Ignore if not started yet). Fix: Check frontend logs."
}

Write-Host "Doctor check complete."
