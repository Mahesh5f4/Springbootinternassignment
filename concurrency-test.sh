#!/bin/bash

# Concurrency Test Script
# Tests that exactly 100 bot comments can be added to a post concurrently
# Tests that request 101+ are rejected with 429 Too Many Requests

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
BASE_URL="${1:-http://localhost:8080}"
POST_ID="${2:-1}"
BOT_BASE_ID=1000
CONCURRENT_REQUESTS=200

echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}Spring Boot Assignment - Concurrency Test${NC}"
echo -e "${YELLOW}========================================${NC}"
echo "Base URL: $BASE_URL"
echo "Post ID: $POST_ID"
echo "Concurrent Requests: $CONCURRENT_REQUESTS"
echo "Expected Result: Exactly 100 successful comments"
echo ""

# Create temp directory for results
TEMP_DIR=$(mktemp -d)
RESULTS_FILE="$TEMP_DIR/results.txt"
ERROR_FILE="$TEMP_DIR/errors.txt"

> "$RESULTS_FILE"
> "$ERROR_FILE"

echo -e "${YELLOW}Sending $CONCURRENT_REQUESTS concurrent requests...${NC}"

# Send concurrent requests
for i in $(seq 1 $CONCURRENT_REQUESTS); do
  {
    BOT_ID=$((BOT_BASE_ID + i))
    RESPONSE=$(curl -s -w "\n%{http_code}" -X POST \
      "$BASE_URL/api/posts/$POST_ID/comments" \
      -H "Content-Type: application/json" \
      -d "{
        \"authorId\": $BOT_ID,
        \"authorType\": \"BOT\",
        \"content\": \"Concurrent bot comment $i\",
        \"parentCommentId\": null
      }" 2>/dev/null)
    
    STATUS=$(echo "$RESPONSE" | tail -1)
    
    if [ "$STATUS" = "201" ]; then
      echo "201" >> "$RESULTS_FILE"
    elif [ "$STATUS" = "429" ]; then
      echo "429" >> "$RESULTS_FILE"
    else
      echo "ERROR: $STATUS" >> "$ERROR_FILE"
    fi
  } &
  
  # Limit concurrency to prevent too many open connections
  if [ $((i % 10)) -eq 0 ]; then
    wait
  fi
done

# Wait for all background jobs to complete
wait

echo -e "${GREEN}All requests completed.${NC}"
echo ""

# Count results
SUCCESS_COUNT=$(grep -c "^201$" "$RESULTS_FILE" || echo 0)
LIMIT_COUNT=$(grep -c "^429$" "$RESULTS_FILE" || echo 0)
ERROR_COUNT=$(wc -l < "$ERROR_FILE")
TOTAL=$((SUCCESS_COUNT + LIMIT_COUNT))

echo -e "${YELLOW}Results:${NC}"
echo "  Successful (201): $SUCCESS_COUNT"
echo "  Limit Exceeded (429): $LIMIT_COUNT"
echo "  Errors: $ERROR_COUNT"
echo "  Total: $TOTAL"
echo ""

# Fetch final comment count
echo -e "${YELLOW}Waiting 2 seconds for database sync...${NC}"
sleep 2

FINAL_COUNT=$(curl -s "$BASE_URL/api/posts/$POST_ID" | grep -o '"commentCount":[0-9]*' | grep -o '[0-9]*' || echo "ERROR")

echo -e "${YELLOW}Final Comment Count in Database: $FINAL_COUNT${NC}"
echo ""

# Verify test passed
if [ "$SUCCESS_COUNT" = "100" ] && [ "$LIMIT_COUNT" = "100" ] && [ "$FINAL_COUNT" = "100" ]; then
  echo -e "${GREEN}✓ TEST PASSED${NC}"
  echo "  - Exactly 100 comments successfully created"
  echo "  - Exactly 100 requests rejected with 429"
  echo "  - Database shows exactly 100 comments"
  CLEANUP_CODE=0
else
  echo -e "${RED}✗ TEST FAILED${NC}"
  if [ "$SUCCESS_COUNT" != "100" ]; then
    echo "  ✗ Expected 100 successful requests, got $SUCCESS_COUNT"
  fi
  if [ "$FINAL_COUNT" != "100" ]; then
    echo "  ✗ Expected 100 final comments, got $FINAL_COUNT"
  fi
  CLEANUP_CODE=1
fi

# Cleanup
rm -rf "$TEMP_DIR"

echo ""
exit $CLEANUP_CODE
