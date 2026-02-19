#!/bin/bash
set -e

# Run Doctor
./scripts/doctor.sh

# Start Infrastructure
echo "Starting Infrastructure..."
docker compose -f infra/docker-compose.yml up -d

# Wait for DB (simple sleep or netcat loop)
echo "Waiting for Database..."
sleep 5

# Build Backend
echo "Building Backend..."
cd backend/api
./mvnw -DskipTests clean package

# Start Backend (Background)
echo "Starting Backend..."
./mvnw spring-boot:run &
BACKEND_PID=$!
echo "Backend started with PID $BACKEND_PID"

# Start Frontend
echo "Starting Frontend..."
cd ../../frontend
if [ ! -d "node_modules" ]; then
    npm install
fi
npm run dev

# Cleanup on exit
trap "kill $BACKEND_PID" EXIT
