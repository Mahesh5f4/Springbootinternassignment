#!/bin/bash

# Quick Setup and Run Script
# One-command to build, start services, and test the application

set -e

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}Spring Boot Assignment - Quick Setup${NC}"
echo -e "${YELLOW}========================================${NC}"
echo ""

# Check prerequisites
echo -e "${YELLOW}[1/5] Checking prerequisites...${NC}"

if ! command -v docker &> /dev/null; then
  echo -e "${RED}✗ Docker not found. Please install Docker.${NC}"
  exit 1
fi

if ! command -v docker-compose &> /dev/null; then
  echo -e "${RED}✗ Docker Compose not found. Please install Docker Compose.${NC}"
  exit 1
fi

if ! command -v mvn &> /dev/null; then
  echo -e "${RED}✗ Maven not found. Please install Maven.${NC}"
  exit 1
fi

echo -e "${GREEN}✓ All prerequisites found${NC}"
echo ""

# Clean up old containers
echo -e "${YELLOW}[2/5] Cleaning up old containers...${NC}"
docker-compose down -v 2>/dev/null || true
echo -e "${GREEN}✓ Old containers cleaned${NC}"
echo ""

# Build Maven project
echo -e "${YELLOW}[3/5] Building project with Maven...${NC}"
mvn clean install -q -DskipTests
echo -e "${GREEN}✓ Project built successfully${NC}"
echo ""

# Start Docker services
echo -e "${YELLOW}[4/5] Starting Docker services...${NC}"
docker-compose up -d
echo -e "${GREEN}✓ Services started${NC}"
echo ""

# Wait for services to be ready
echo -e "${YELLOW}[5/5] Waiting for services to be ready...${NC}"
sleep 10

# Check health
HEALTH_CHECK=$(curl -s http://localhost:8080/api/health | grep -c "status" || echo 0)

if [ "$HEALTH_CHECK" -gt 0 ]; then
  echo -e "${GREEN}✓ Application is healthy${NC}"
  echo ""
  echo -e "${GREEN}========================================${NC}"
  echo -e "${GREEN}Setup Complete!${NC}"
  echo -e "${GREEN}========================================${NC}"
  echo ""
  echo "Application available at: http://localhost:8080"
  echo "PostgreSQL available at: localhost:5432"
  echo "Redis available at: localhost:6379"
  echo ""
  echo "Quick test:"
  echo "  curl http://localhost:8080/api/health"
  echo ""
  echo "View logs:"
  echo "  docker-compose logs -f app"
  echo ""
  echo "Stop services:"
  echo "  docker-compose down"
  echo ""
else
  echo -e "${RED}✗ Health check failed. Check logs with: docker-compose logs app${NC}"
  exit 1
fi
