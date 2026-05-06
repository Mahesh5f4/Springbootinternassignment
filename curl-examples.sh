#!/bin/bash

# CURL Examples for Spring Boot Assignment API
# Copy and paste these commands to test the API

BASE_URL="http://localhost:8080"

echo "=========================================="
echo "Spring Boot Assignment - CURL Examples"
echo "=========================================="
echo ""

# 1. Health Check
echo "[1] Health Check"
echo "Command:"
echo "curl -X GET $BASE_URL/api/health"
echo ""
echo "Response:"
curl -s -X GET $BASE_URL/api/health | jq .
echo ""
echo ""

# 2. Create User Post
echo "[2] Create User Post"
echo "Command:"
echo "curl -X POST $BASE_URL/api/posts \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"authorId\": 1, \"authorType\": \"USER\", \"content\": \"Hello, Spring Boot 3!\"}'"
echo ""
echo "Response:"
POST_RESPONSE=$(curl -s -X POST $BASE_URL/api/posts \
  -H 'Content-Type: application/json' \
  -d '{"authorId": 1, "authorType": "USER", "content": "Hello, Spring Boot 3!"}')

POST_ID=$(echo $POST_RESPONSE | jq -r '.id')
echo $POST_RESPONSE | jq .

echo ""
echo "Saved POST_ID: $POST_ID"
echo ""
echo ""

# 3. Create Another User Post
echo "[3] Create User Post (for concurrency testing)"
POST_URL_RESPONSE=$(curl -s -X POST $BASE_URL/api/posts \
  -H 'Content-Type: application/json' \
  -d '{"authorId": 2, "authorType": "USER", "content": "Testing post for concurrency"}')

POST_ID_FOR_CONCURRENCY=$(echo $POST_URL_RESPONSE | jq -r '.id')
echo "Response:"
echo $POST_URL_RESPONSE | jq .
echo ""
echo "Saved POST_ID_FOR_CONCURRENCY: $POST_ID_FOR_CONCURRENCY"
echo ""
echo ""

# 4. Like Post
echo "[4] Like Post"
echo "Command:"
echo "curl -X POST $BASE_URL/api/posts/$POST_ID/like \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"userId\": 2}'"
echo ""
echo "Response:"
curl -s -X POST "$BASE_URL/api/posts/$POST_ID/like" \
  -H 'Content-Type: application/json' \
  -d '{"userId": 2}' | jq .
echo ""
echo ""

# 5. Add User Comment
echo "[5] Add User Comment"
echo "Command:"
echo "curl -X POST $BASE_URL/api/posts/$POST_ID/comments \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"authorId\": 3, \"authorType\": \"USER\", \"content\": \"Great post!\", \"parentCommentId\": null}'"
echo ""
echo "Response:"
COMMENT_RESPONSE=$(curl -s -X POST "$BASE_URL/api/posts/$POST_ID/comments" \
  -H 'Content-Type: application/json' \
  -d '{"authorId": 3, "authorType": "USER", "content": "Great post!", "parentCommentId": null}')

COMMENT_ID=$(echo $COMMENT_RESPONSE | jq -r '.id')
echo $COMMENT_RESPONSE | jq .
echo ""
echo "Saved COMMENT_ID: $COMMENT_ID"
echo ""
echo ""

# 6. Add Reply to Comment
echo "[6] Add Reply to Comment (nested)"
echo "Command:"
echo "curl -X POST $BASE_URL/api/posts/$POST_ID/comments \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"authorId\": 4, \"authorType\": \"USER\", \"content\": \"I agree!\", \"parentCommentId\": $COMMENT_ID}'"
echo ""
echo "Response:"
curl -s -X POST "$BASE_URL/api/posts/$POST_ID/comments" \
  -H 'Content-Type: application/json' \
  -d '{"authorId": 4, "authorType": "USER", "content": "I agree!", "parentCommentId": '$COMMENT_ID'}' | jq .
echo ""
echo ""

# 7. Add Bot Comment
echo "[7] Add Bot Comment"
echo "Command:"
echo "curl -X POST $BASE_URL/api/posts/$POST_ID/comments \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"authorId\": 100, \"authorType\": \"BOT\", \"content\": \"AI Analysis: This is interesting\", \"parentCommentId\": null}'"
echo ""
echo "Response:"
curl -s -X POST "$BASE_URL/api/posts/$POST_ID/comments" \
  -H 'Content-Type: application/json' \
  -d '{"authorId": 100, "authorType": "BOT", "content": "AI Analysis: This is interesting", "parentCommentId": null}' | jq .
echo ""
echo ""

# 8. Get Post Details
echo "[8] Get Post Details"
echo "Command:"
echo "curl -X GET $BASE_URL/api/posts/$POST_ID"
echo ""
echo "Response:"
curl -s -X GET "$BASE_URL/api/posts/$POST_ID" | jq .
echo ""
echo ""

# 9. Concurrency Test - 10 Rapid Bot Comments
echo "[9] Concurrency Test - Sending 10 Rapid Bot Comments"
echo "Command: (sending 10 requests in background)"
echo ""

CONCURRENT_SUCCESS=0
CONCURRENT_FAILED=0

for i in {1..10}; do
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/posts/$POST_ID_FOR_CONCURRENCY/comments" \
    -H 'Content-Type: application/json' \
    -d '{"authorId": '$((200 + i))', "authorType": "BOT", "content": "Concurrent comment '$i'", "parentCommentId": null}')
  
  if [ "$STATUS" = "201" ]; then
    ((CONCURRENT_SUCCESS++))
  else
    ((CONCURRENT_FAILED++))
  fi
done &

wait

echo "Concurrent Success (201): $CONCURRENT_SUCCESS"
echo "Concurrent Failed: $CONCURRENT_FAILED"
echo ""
echo ""

# 10. Get Updated Post
echo "[10] Get Post After Comments"
echo "Command:"
echo "curl -X GET $BASE_URL/api/posts/$POST_ID"
echo ""
echo "Response:"
curl -s -X GET "$BASE_URL/api/posts/$POST_ID" | jq .
echo ""
echo ""

echo "=========================================="
echo "Examples completed!"
echo "=========================================="
echo ""
echo "For full concurrency test (200 requests), run:"
echo "  bash concurrency-test.sh"
echo ""
