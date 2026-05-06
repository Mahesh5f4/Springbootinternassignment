# API Quick Reference

## Base URL
```
http://localhost:8080
```

## Endpoints

### Posts

#### Create Post
```
POST /api/posts
Content-Type: application/json

Request:
{
  "authorId": 1,
  "authorType": "USER|BOT",
  "content": "string"
}

Response: 201 Created
{
  "id": 1,
  "authorId": 1,
  "authorType": "USER",
  "content": "string",
  "createdAt": 1234567890,
  "viralifityScore": 0
}
```

#### Get Post
```
GET /api/posts/{postId}

Response: 200 OK
{
  "id": 1,
  "authorId": 1,
  "authorType": "USER",
  "content": "string",
  "createdAt": 1234567890,
  "viralifityScore": 120,
  "commentCount": 5,
  "likeCount": 3
}
```

### Comments

#### Create Comment
```
POST /api/posts/{postId}/comments
Content-Type: application/json

Request:
{
  "authorId": 2,
  "authorType": "USER|BOT",
  "content": "string",
  "parentCommentId": null|1
}

Response: 201 Created
{
  "id": 1,
  "postId": 1,
  "parentCommentId": null,
  "authorId": 2,
  "authorType": "USER",
  "content": "string",
  "depthLevel": 0,
  "createdAt": 1234567890
}

Error (Limit Exceeded): 429 Too Many Requests
{
  "status": "TOO_MANY_REQUESTS",
  "message": "Post has reached maximum bot replies limit (100)...",
  "timestamp": 1234567890
}

Error (Max Depth): 400 Bad Request
{
  "status": "BAD_REQUEST",
  "message": "Comment depth cannot exceed 20",
  "timestamp": 1234567890
}
```

### Likes

#### Like Post
```
POST /api/posts/{postId}/like
Content-Type: application/json

Request:
{
  "userId": 1
}

Response: 201 Created
{
  "postId": 1,
  "userId": 1,
  "viralifityScore": 20,
  "message": "Post liked successfully"
}
```

### Health

#### Health Check
```
GET /api/health

Response: 200 OK
{
  "status": "UP",
  "timestamp": "1234567890"
}
```

## HTTP Status Codes

| Code | Meaning | Scenario |
|------|---------|----------|
| 201 | Created | Resource successfully created |
| 200 | OK | Request successful |
| 400 | Bad Request | Validation error (e.g., max depth exceeded) |
| 404 | Not Found | Resource not found |
| 429 | Too Many Requests | Bot comment limit exceeded |
| 500 | Internal Server Error | Unexpected server error |

## Request Constraints

| Field | Constraint | Example |
|-------|-----------|---------|
| content | Not blank | "Hello world!" |
| authorId | Not null | 1 |
| authorType | USER or BOT | "USER" |
| parentCommentId | Optional, valid comment ID | null or 1 |
| userId | Not null | 1 |

## Virality Score Rules

| Action | Score Increase | Author Type |
|--------|---------------|----|
| Like | +20 | USER |
| Comment | +50 | USER |
| Comment | +1 | BOT |

## Concurrency Rules

| Rule | Limit | Details |
|------|-------|---------|
| Bot Comments per Post | 100 | INCR atomic operation, returns 429 if exceeded |
| Comment Depth | 20 | Validation before database save |
| Bot-Human Cooldown | 10 minutes | Same bot cannot interact with same user within 10 min |
| Notification Throttle | 15 minutes | User receives 1 notification per 15 min window |

## Common cURL Examples

### Create Post
```bash
curl -X POST http://localhost:8080/api/posts \
  -H "Content-Type: application/json" \
  -d '{"authorId":1,"authorType":"USER","content":"Hello!"}'
```

### Add Comment
```bash
curl -X POST http://localhost:8080/api/posts/1/comments \
  -H "Content-Type: application/json" \
  -d '{"authorId":2,"authorType":"BOT","content":"Nice post!","parentCommentId":null}'
```

### Like Post
```bash
curl -X POST http://localhost:8080/api/posts/1/like \
  -H "Content-Type: application/json" \
  -d '{"userId":1}'
```

### Get Post
```bash
curl -X GET http://localhost:8080/api/posts/1
```

### Health Check
```bash
curl -X GET http://localhost:8080/api/health
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| SPRING_DATASOURCE_URL | jdbc:postgresql://localhost:5432/assignment_db | PostgreSQL URL |
| SPRING_DATASOURCE_USERNAME | postgres | DB Username |
| SPRING_DATASOURCE_PASSWORD | postgres_password | DB Password |
| SPRING_REDIS_HOST | localhost | Redis hostname |
| SPRING_REDIS_PORT | 6379 | Redis port |
| SPRING_REDIS_PASSWORD | redis_password | Redis password |

## Docker Commands

```bash
# Start all services
docker-compose up -d

# Stop all services
docker-compose down

# View logs
docker-compose logs -f app

# Execute database command
docker-compose exec postgres psql -U postgres -d assignment_db

# Connect to Redis
docker-compose exec redis redis-cli -a redis_password
```

## Development Tips

### View Database
```bash
docker-compose exec postgres psql -U postgres -d assignment_db -c "SELECT COUNT(*) FROM comments;"
```

### Monitor Redis
```bash
docker-compose exec redis redis-cli -a redis_password
KEYS *
KEYS post:1:*
GET post:1:virality_score
```

### Clear Redis
```bash
docker-compose exec redis redis-cli -a redis_password FLUSHALL
```

### View Application Logs
```bash
docker-compose logs -f app --tail=100
```
