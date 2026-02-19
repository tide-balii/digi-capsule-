# Setup Guide — Digi Capsule

> For a complete overview, see the [README](../README.md) in the repository root.
> This document covers extended topics: SMTP configuration, MinIO setup, and common issues.

---

## Prerequisites

All required tools and install commands:

| Tool | Version | Windows | Mac / Linux |
|---|---|---|---|
| Git | Any | Built-in or `winget install Git.Git` | `brew install git` |
| Docker Desktop | Latest | [docker.com](https://www.docker.com/products/docker-desktop/) | Same |
| Java (JDK) | 21 | `winget install Azul.Zulu.21.JDK` | `brew install openjdk@21` |
| Maven | 3.9+ | `winget install Apache.Maven` | `brew install maven` |
| Node.js | 20 LTS | `winget install OpenJS.NodeJS.LTS` | `brew install node` |

> There is **no Maven wrapper** (`mvnw`) committed to this repository. Use your system `mvn` command.

---

## Starting the Full Stack

### Windows (PowerShell)

```powershell
.\scripts\dev.ps1
```

### Step-by-step (Windows or Mac/Linux)

```powershell
# 1. Start infrastructure
docker compose -f infra/docker-compose.yml up -d

# 2. Start backend (new terminal)
cd backend/api
mvn spring-boot:run -DskipTests

# 3. Start frontend (new terminal)
cd frontend
npm install
npm run dev
```

---

## Environment Doctor

The doctor script checks Git, Docker, Node, Java, Maven, open ports, and service health:

```powershell
.\scripts\doctor.ps1        # Windows
bash scripts/doctor.sh      # Mac / Linux
```

---

## Email Configuration

### Local Development (default)

Outgoing email is captured by **MailHog** — no configuration required.

- SMTP: `localhost:1025`
- Web UI: `http://localhost:8025`

### Real SMTP Provider

Set the following environment variables before starting the backend:

| Variable | Description | Default |
|---|---|---|
| `MAIL_HOST` | SMTP host | `localhost` |
| `MAIL_PORT` | SMTP port | `1025` |
| `MAIL_USERNAME` | SMTP username | `test` |
| `MAIL_PASSWORD` | SMTP password | `test` |
| `MAIL_AUTH` | Enable authentication | `false` |
| `MAIL_TLS` | Enable STARTTLS | `false` |

**Example — Gmail App Password:**

```bash
export MAIL_HOST=smtp.gmail.com
export MAIL_PORT=587
export MAIL_USERNAME=your-email@gmail.com
export MAIL_PASSWORD=your-app-password
export MAIL_AUTH=true
export MAIL_TLS=true
```

Send a test email without creating a capsule:

```powershell
.\scripts\send_test_email.ps1 you@example.com
# Mac/Linux:
bash scripts/send_test_email.sh you@example.com
```

---

## MinIO (Object Storage)

MinIO runs automatically via Docker Compose.

- API endpoint: `http://localhost:9000`
- Console: `http://localhost:9001` (login: `minio` / `minio12345`)

The backend creates the `digicapsule` bucket on first upload if it does not exist.

To browse stored files, log in to the MinIO console and navigate to **Buckets > digicapsule**.

---

## Flyway Migrations

Database migrations via Flyway are **disabled in the default profile** and **enabled in the `dev` profile**.

To run with the `dev` profile (recommended for development):

```powershell
cd backend/api
mvn spring-boot:run -Dspring-boot.run.profiles=dev -DskipTests
```

The default profile uses `spring.jpa.hibernate.ddl-auto=update` (Hibernate auto-DDL) which is sufficient for local development without pre-existing migration scripts.

---

## Debug Controller

A development-only controller at `/api/v1/debug` is active when the `dev` or `default` profile is loaded and **disabled in production** (`@Profile("!prod")`). Use it to trigger test emails or inspect internal state without creating real capsules.
