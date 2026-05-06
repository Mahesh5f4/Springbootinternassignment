#!/bin/bash

# Startup script - Builds and runs the application locally

# Exit on error
set -e

echo "=========================================="
echo "Spring Boot Assignment - Local Startup"
echo "=========================================="
echo ""

# Check if Java is installed
if ! command -v java &> /dev/null; then
    echo "Error: Java not found. Please install Java 17+."
    exit 1
fi

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "Error: Maven not found. Please install Maven 3.9+."
    exit 1
fi

echo "[1/3] Building project..."
mvn clean package -q -DskipTests

echo "[2/3] Starting Redis locally (via docker)..."
docker run -d --name redis-local -p 6379:6379 redis:7-alpine || true
sleep 1

echo "[3/3] Starting PostgreSQL locally (via docker)..."
docker run -d --name postgres-local \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres_password \
  -e POSTGRES_DB=assignment_db \
  -p 5432:5432 \
  postgres:15-alpine || true
sleep 3

echo ""
echo "=========================================="
echo "Environment Ready - Starting Application"
echo "=========================================="
echo ""

# Export environment variables
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/assignment_db
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres_password
export SPRING_REDIS_HOST=localhost
export SPRING_REDIS_PORT=6379
export SPRING_REDIS_PASSWORD=redis_password

# Run application
java -jar target/spring-boot-assignment-1.0.0.jar
