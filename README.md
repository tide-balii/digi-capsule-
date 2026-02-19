# Digi Capsule

Digi Capsule is a time-capsule web application that lets users write messages, attach files, and schedule them to be unlocked and delivered at a future date.

---

## Table of Contents

- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Quickstart](#quickstart)
- [Environment Variables](#environment-variables)
- [Ports](#ports)
- [Running Tests and Verification Scripts](#running-tests-and-verification-scripts)
- [Resetting Local Dev Data](#resetting-local-dev-data)
- [Troubleshooting](#troubleshooting)
- [Repo Structure](#repo-structure)
- [Licence](#licence)

---

## Architecture

```
Browser
  └── Frontend (Next.js 16, port 3000)
        └── REST API calls (credentials: include)
              └── Backend (Spring Boot 3.2, port 8080)
                    ├── PostgreSQL 16 (port 5433)
                    ├── Redis 7 (port 6379)
                    ├── MinIO / S3-compatible (ports 9000, 9001)
                    └── MailHog SMTP (ports 1025, 8025)
```

All infrastructure services run locally via Docker Compose (`infra/docker-compose.yml`).

---

## Prerequisites

| Tool | Required version | Installation |
|---|---|---|
| Git | Any | [git-scm.com](https://git-scm.com/downloads) |
| Docker Desktop | Latest | [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop/) |
| Java (JDK) | 21 | `winget install Azul.Zulu.21.JDK` or `brew install openjdk@21` |
| Maven | 3.9+ | `winget install Apache.Maven` or `brew install maven` |
| Node.js | 20 LTS | `winget install OpenJS.NodeJS.LTS` or `brew install node` |

> **OneDrive warning**: If the repo is inside an OneDrive-synced folder, Java compilation may fail due to file-locking during sync. Move the repo to a non-synced path (e.g., `C:\dev\`) before starting.

---

## Quickstart

All commands are run from the **repository root** unless noted.

### Step 1 — Start infrastructure

```powershell
docker compose -f infra/docker-compose.yml up -d
```

Wait for all four containers to report `Started` or `Healthy` (`postgres`, `redis`, `minio`, `mailhog`).

### Step 2 — Run the backend

```powershell
cd backend/api
mvn spring-boot:run -DskipTests
```

The API is ready when the log shows:
```
Started DigicapsuleApiApplication in X seconds
```

Health check: `http://localhost:8080/actuator/health`

### Step 3 — Run the frontend

Open a second terminal in the repo root:

```powershell
cd frontend
npm install
npm run dev
```

The app is available at `http://localhost:3000`.

### One-command start (Windows only)

The `scripts/dev.ps1` script runs Steps 1-3 in sequence:

```powershell
.\scripts\dev.ps1
```

---

## Environment Variables

The application uses sensible local defaults for all services and **runs without any `.env` file** in the default profile.

If you need to override defaults — for example, to connect to a real SMTP provider, use a different database, or set a custom JWT secret — copy the example file and edit it:

```powershell
# Infrastructure (Docker Compose overrides)
Copy-Item .env.example infra/.env

# Backend (Spring Boot overrides)
Copy-Item backend/api/.env.example backend/api/.env

# Frontend (Next.js public vars)
Copy-Item frontend/.env.local.example frontend/.env.local
```

### Infrastructure (`infra/.env`)

See [`.env.example`](.env.example) at the repo root.

| Variable | Default | Description |
|---|---|---|
| `POSTGRES_USER` | `postgres` | PostgreSQL superuser |
| `POSTGRES_PASSWORD` | `postgres` | PostgreSQL password |
| `POSTGRES_DB` | `digicapsule` | Database name |
| `MINIO_ROOT_USER` | `minio` | MinIO admin username |
| `MINIO_ROOT_PASSWORD` | `minio12345` | MinIO admin password |

### Backend (`backend/api/.env`)

See [`backend/api/.env.example`](backend/api/.env.example).

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5433/digicapsule` | JDBC connection URL |
| `DB_USER` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | *(base64 dev key)* | JWT signing secret — **change in production** |
| `JWT_EXPIRATION` | `86400000` | Token lifetime in milliseconds (24 h) |
| `AWS_ACCESS_KEY` | `minio` | MinIO / S3 access key |
| `AWS_SECRET_KEY` | `minio12345` | MinIO / S3 secret key |
| `S3_ENDPOINT` | `http://localhost:9000` | MinIO endpoint URL |
| `S3_BUCKET` | `digicapsule` | Storage bucket name |
| `S3_REGION` | `us-east-1` | S3 region (MinIO ignores this) |
| `MAIL_HOST` | `localhost` | SMTP host |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_USERNAME` | `test` | SMTP username |
| `MAIL_PASSWORD` | `test` | SMTP password |
| `MAIL_AUTH` | `false` | Enable SMTP authentication |
| `MAIL_TLS` | `false` | Enable STARTTLS |

### Frontend (`frontend/.env.local`)

See [`frontend/.env.local.example`](frontend/.env.local.example).

| Variable | Default | Description |
|---|---|---|
| `NEXT_PUBLIC_API_BASE_URL` | `http://localhost:8080` | Backend base URL |

---

## Ports

| Service | Port(s) | URL |
|---|---|---|
| Frontend (Next.js) | 3000 | http://localhost:3000 |
| Backend (Spring Boot) | 8080 | http://localhost:8080 |
| PostgreSQL | 5433 | `localhost:5433` (host port mapped from container 5432) |
| Redis | 6379 | `localhost:6379` |
| MinIO API | 9000 | http://localhost:9000 |
| MinIO Console | 9001 | http://localhost:9001 |
| MailHog SMTP | 1025 | `localhost:1025` |
| MailHog Web UI | 8025 | http://localhost:8025 |

---

## Running Tests and Verification Scripts

### Environment doctor (check prerequisites and running services)

```powershell
.\scripts\doctor.ps1           # Windows
bash scripts/doctor.sh         # Mac / Linux
```

### End-to-end verification

Requires the full stack (backend + frontend + Docker services) to be running.

```powershell
node scripts/e2e_verification.js
```

### Session / auth round-trip

```powershell
node scripts/test_session.js
```

### Email delivery test

```powershell
node scripts/test_email.js
# or send a test email to a specific address:
.\scripts\send_test_email.ps1 you@example.com
```

View captured emails at `http://localhost:8025` (MailHog).

### Backend unit tests

```powershell
cd backend/api
mvn test
```

---

## Resetting Local Dev Data

The reset script truncates all user-related tables from the local Docker PostgreSQL database and restores sequences to zero. It will confirm the container is running before executing.

```powershell
.\scripts\reset_dev_data.ps1
```

**Tables affected** (in foreign-key order):
`delivery_access_events` → `deliveries` → `attachments` → `capsules` → `users`

After the reset, all counts are reported and you can register a fresh account at `http://localhost:3000/register`.

---

## Troubleshooting

### Login or registration fails silently

Confirm CORS is not blocking credentials. Open the browser DevTools Network tab and check that the response to `/api/v1/auth/login` includes:

```
Set-Cookie: dc_access=...; Path=/; HttpOnly; SameSite=Lax
Access-Control-Allow-Credentials: true
Access-Control-Allow-Origin: http://localhost:3000
```

If the cookie is missing, ensure the backend is actually running on port 8080.

### Port already in use

Run the doctor script to identify which processes are using the required ports:

```powershell
.\scripts\doctor.ps1
```

To find and kill a process on a specific port (Windows):

```powershell
netstat -ano | findstr :8080
taskkill /PID <pid> /F
```

### Docker container not starting

```powershell
docker compose -f infra/docker-compose.yml logs postgres
docker compose -f infra/docker-compose.yml down
docker compose -f infra/docker-compose.yml up -d
```

### Backend fails to connect to PostgreSQL

Verify the Postgres container is healthy and that port 5433 is reachable:

```powershell
docker ps
(Test-NetConnection -ComputerName localhost -Port 5433).TcpTestSucceeded
```

The backend JDBC URL defaults to `localhost:5433` (not the standard 5432 — the Docker port mapping shifts it).

### Maven cannot find `mvnw`

There is no Maven wrapper committed to this repository. Use the system `mvn` command directly (Maven 3.9+ required). Running `.\scripts\dev.ps1` auto-detects a system Maven installation.

### OneDrive sync conflicts

Move the repository to a path that is not synced by OneDrive (e.g., `C:\dev\digi-capsule`). OneDrive can lock `.class` files mid-build and cause unpredictable Maven errors.

---

## Repo Structure

```
digi-capsule/
├── backend/
│   └── api/                   Spring Boot 3.2 API (Java 21)
│       ├── src/main/java/     Application source
│       ├── src/main/resources/ application.yml, Flyway migrations
│       └── pom.xml
├── frontend/                  Next.js 16 app (TypeScript, Tailwind 4)
│   ├── app/                   App Router pages
│   ├── components/            Shared UI components
│   └── lib/                   API client, utilities
├── infra/
│   └── docker-compose.yml     Postgres, Redis, MinIO, MailHog
├── scripts/
│   ├── dev.ps1                Start full stack (Windows)
│   ├── dev.sh                 Start full stack (Mac/Linux)
│   ├── doctor.ps1 / .sh       Environment health check
│   ├── reset_dev_data.ps1     Wipe and reset local database
│   ├── send_test_email.ps1    Send a test email via MailHog
│   ├── e2e_verification.js    End-to-end smoke test
│   ├── test_session.js        Auth round-trip test
│   └── test_email.js          Email delivery test
├── docs/
│   └── SETUP.md               Extended setup notes and email configuration
├── .env.example               Docker Compose env variable template
└── README.md                  This file
```

---

## Licence

MIT Licence. See [LICENCE](LICENCE) for details.
