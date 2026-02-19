#!/bin/bash
set -e

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
NC='\033[0m'

print_result() {
    if [ "$2" == "PASS" ]; then
        echo -e "[${GREEN}PASS${NC}] $1 $3"
    elif [ "$2" == "WARN" ]; then
        echo -e "[${YELLOW}WARN${NC}] $1 $3"
    else
        echo -e "[${RED}FAIL${NC}] $1 $3"
    fi
}

echo "Running Environment Doctor..."
echo "============================="

# 1. Git
if command -v git &> /dev/null; then
    print_result "Git" "PASS"
else
    print_result "Git" "FAIL" "Git is not installed. Fix: Install Git."
fi

# 2. Docker
if docker info &> /dev/null; then
    print_result "Docker" "PASS"
else
    print_result "Docker" "FAIL" "Docker is not running or not installed. Fix: Start Docker Desktop."
fi

# 3. Node & NPM
if command -v node &> /dev/null; then
    print_result "Node.js" "PASS" "($(node -v))"
else
    print_result "Node.js" "FAIL" "Node.js is not installed. Fix: Install Node LTS."
fi

if command -v npm &> /dev/null; then
    print_result "NPM" "PASS" "($(npm -v))"
else
    print_result "NPM" "FAIL" "NPM is not installed. Fix: Install Node LTS."
fi

# 4. Java 21
if command -v java &> /dev/null; then
    JAVA_VER=$(java -version 2>&1 | head -n 1)
    if [[ "$JAVA_VER" == *"21"* ]]; then
        print_result "Java 21" "PASS" "($JAVA_VER)"
    else
        print_result "Java 21" "FAIL" "Found: $JAVA_VER. REQUIRED: Java 21. Fix: Install Java 21."
    fi
else
    print_result "Java 21" "FAIL" "Java is not installed. Fix: Install Java 21."
fi

# 5. Maven Wrapper
if [ -f "../backend/api/mvnw" ]; then
    print_result "Maven Wrapper" "PASS"
else
    print_result "Maven Wrapper" "FAIL" "Missing backend/api/mvnw. Fix: Check repo."
fi

# 6. Ports
check_port() {
    if nc -z localhost $1 &> /dev/null; then
        print_result "Port $1 ($2)" "WARN" "In use"
    else
        print_result "Port $1 ($2)" "PASS" "Free"
    fi
}
check_port 3000 "Frontend"
check_port 8080 "Backend"
check_port 5433 "Postgres"
check_port 6379 "Redis"
check_port 9000 "MinIO API"

# 7. Docker Services
if [ -f "../infra/docker-compose.yml" ]; then
    if docker compose -f ../infra/docker-compose.yml ps --format "json" &> /dev/null; then
        print_result "Docker Services" "PASS" "Compose file valid"
    else
        print_result "Docker Services" "WARN" "Could not check services. Fix: docker compose up -d"
    fi
fi

# 8. Backend Health
if curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health | grep -q "200"; then
    print_result "Backend Health" "PASS" "Reachable"
else
    print_result "Backend Health" "WARN" "Not reachable. Fix: Check logs."
fi

# 9. Frontend Reachable
if curl -s -o /dev/null -w "%{http_code}" http://localhost:3000 | grep -q "200"; then
    print_result "Frontend Health" "PASS" "Reachable"
else
    print_result "Frontend Health" "WARN" "Not reachable. Fix: Check logs."
fi

echo "Doctor check complete."
