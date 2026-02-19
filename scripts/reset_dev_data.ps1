# reset_dev_data.ps1 — Wipe all user-related data from LOCAL dev Postgres
# Targets the Docker container (infra-postgres-1) on port 5433, database "digicapsule".
# Safe to re-run at any time. Does NOT affect production.

$ErrorActionPreference = "Stop"

# ---------- configuration ----------
$container  = "infra-postgres-1"
$database   = "digicapsule"
$pgUser     = "postgres"

# ---------- safety checks ----------
Write-Host ""
Write-Host "=== Digi-Capsule  Dev Data Reset ===" -ForegroundColor Cyan
Write-Host "Target : docker container '$container' -> database '$database'" -ForegroundColor DarkGray
Write-Host ""

# Verify Docker is running
try { docker ps | Out-Null } catch {
    Write-Host "ERROR: Docker is not running." -ForegroundColor Red; exit 1
}

# Verify the target container exists and is running
$status = docker inspect -f '{{.State.Status}}' $container 2>&1
if ($LASTEXITCODE -ne 0 -or $status -ne "running") {
    Write-Host "ERROR: Container '$container' is not running." -ForegroundColor Red
    Write-Host "Start infrastructure first:  docker compose -f infra/docker-compose.yml up -d" -ForegroundColor Yellow
    exit 1
}

Write-Host "Container '$container' is running." -ForegroundColor Green

# ---------- SQL (FK-safe order) ----------
$sql = @"
BEGIN;
TRUNCATE TABLE delivery_access_events, deliveries, attachments, capsules, users
    RESTART IDENTITY CASCADE;
COMMIT;
SELECT 'users', count(*) FROM users
UNION ALL SELECT 'capsules', count(*) FROM capsules
UNION ALL SELECT 'attachments', count(*) FROM attachments
UNION ALL SELECT 'deliveries', count(*) FROM deliveries
UNION ALL SELECT 'delivery_access_events', count(*) FROM delivery_access_events;
"@

# ---------- execute ----------
Write-Host "Truncating tables..." -ForegroundColor Yellow
docker exec -i $container psql -U $pgUser -d $database -c $sql

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: SQL execution failed." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "Done. All user and capsule data has been cleared." -ForegroundColor Green
Write-Host "You can now register fresh accounts at http://localhost:3000/register" -ForegroundColor Cyan
