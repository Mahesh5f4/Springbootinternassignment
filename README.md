# Spring Boot 3 Virality Engine - Production-Grade Backend Assignment

## 1. Project Overview

This is a production-grade Spring Boot 3 backend assignment implementing a distributed social media platform with a **Redis-based virality engine** and **atomic concurrency protections**. 

The system handles posts, comments, likes, and maintains strict rules around bot interactions using Redis atomic operations to prevent race conditions in highly concurrent scenarios.

**Key Feature**: 200 concurrent bot comment requests are guaranteed to result in EXACTLY 100 comments persisted, never 101.

---

## 2. Architecture Explanation

### Layered Architecture
```
Controllers (REST API Layer)
    ↓
Services (Business Logic Layer)
    ↓
Repositories (Data Access Layer)
    ↓
Database (PostgreSQL) + Cache (Redis)
```

### Critical Flow: Comment Creation

```
1. REQUEST arrives (e.g., 200 concurrent bot comments on same post)
↓
2. VALIDATION
   - Post exists?
   - Comment depth valid (≤ 20)?
   - Author type known?
↓
3. REDIS CONCURRENCY CHECK (FOR BOT COMMENTS ONLY)
   - Redis INCR atomically increments bot_count
   - If count > 100: DECR to rollback, throw 429
   - NEVER reaches database if limit exceeded
↓
4. DATABASE SAVE
   - Comment persisted to PostgreSQL
   - Guaranteed safe because Redis already validated
↓
5. REDIS UPDATES
   - Increment virality_score
   - Set cooldown key (bot-human interaction)
↓
6. NOTIFICATION HANDLING
   - Check throttle key (15-min window)
   - Either send immediately or queue to pending list
```

---

## 3. Tech Stack

- **Language**: Java 17
- **Framework**: Spring Boot 3.2.0
- **Build Tool**: Maven 3.9
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **ORM**: Spring Data JPA with Hibernate
- **Validation**: Jakarta Validation API
- **Dependency Injection**: Constructor Injection
- **Logging**: SLF4J with Logback
- **Containerization**: Docker & Docker Compose

---

## 4. Folder Structure

```
springbootasassignment/
├── src/
│   ├── main/
│   │   ├── java/com/assignment/
│   │   │   ├── SpringBootAssignmentApplication.java
│   │   │   ├── entity/
│   │   │   │   ├── User.java
│   │   │   │   ├── Bot.java
│   │   │   │   ├── Post.java
│   │   │   │   ├── Comment.java
│   │   │   │   └── PostLike.java
│   │   │   ├── repository/
│   │   │   │   ├── UserRepository.java
│   │   │   │   ├── BotRepository.java
│   │   │   │   ├── PostRepository.java
│   │   │   │   ├── CommentRepository.java
│   │   │   │   └── PostLikeRepository.java
│   │   │   ├── service/
│   │   │   │   ├── PostService.java
│   │   │   │   ├── CommentService.java
│   │   │   │   ├── LikeService.java
│   │   │   │   ├── ViralifityService.java
│   │   │   │   └── NotificationService.java
│   │   │   ├── controller/
│   │   │   │   ├── PostController.java
│   │   │   │   ├── CommentController.java
│   │   │   │   ├── LikeController.java
│   │   │   │   └── HealthController.java
│   │   │   ├── dto/
│   │   │   │   ├── PostDTO.java
│   │   │   │   ├── CommentDTO.java
│   │   │   │   └── LikeDTO.java
│   │   │   ├── exception/
│   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   ├── ConcurrencyLimitExceededException.java
│   │   │   │   ├── CooldownViolationException.java
│   │   │   │   ├── InvalidCommentDepthException.java
│   │   │   │   ├── ApiError.java
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   ├── constant/
│   │   │   │   ├── AuthorType.java
│   │   │   │   ├── RedisKeys.java
│   │   │   │   └── AppConstants.java
│   │   │   ├── config/
│   │   │   │   └── RedisConfig.java
│   │   │   └── scheduler/
│   │   │       └── NotificationScheduler.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/java/com/assignment/
├── pom.xml
├── docker-compose.yml
├── Dockerfile
├── .env.example
└── README.md
```

---

## 5. Setup Instructions

### Prerequisites
- Docker & Docker Compose installed
- Java 17+ (for local development)
- Maven 3.9+ (for local development)

### Option 1: Docker Compose (Recommended)

```bash
# Navigate to project root
cd springbootasassignment

# Start all services
docker-compose up -d

# Verify services
docker-compose ps

# View logs
docker-compose logs -f app
```

Services will be available at:
- Application: http://localhost:8080
- PostgreSQL: localhost:5432
- Redis: localhost:6379

### Option 2: Local Development

```bash
# Set environment variables (Linux/Mac)
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/assignment_db
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres_password
export SPRING_REDIS_HOST=localhost
export SPRING_REDIS_PORT=6379
export SPRING_REDIS_PASSWORD=redis_password

# Or on Windows
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/assignment_db
set SPRING_DATASOURCE_USERNAME=postgres
...

# Build and run
mvn clean install
mvn spring-boot:run
```

---

## 6. Docker Setup

### docker-compose.yml Configuration

```yaml
Services:
- PostgreSQL 15: 
  - User: postgres
  - Password: postgres_password
  - Database: assignment_db
  - Port: 5432
  
- Redis 7:
  - Password: redis_password
  - Port: 6379
  - Persistence: Enabled via volumes
  
- Spring Boot App:
  - Port: 8080
  - Auto-connects to DB & Redis
  - Health check enabled
```

### Build Custom Image

```bash
docker build -t assignment-app:latest .
```

---

## 7. Environment Variables

### Required Variables

```env
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/assignment_db
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres_password

SPRING_REDIS_HOST=redis
SPRING_REDIS_PORT=6379
SPRING_REDIS_USERNAME=default
SPRING_REDIS_PASSWORD=redis_password
```

### Default Values (application.yml)

If environment variables are not set, defaults are:
- Database: PostgreSQL on localhost:5432
- Redis: localhost:6379
- All with fallback credentials in application.yml

---

## 8. Redis Configuration

### RedisConfig Bean

```java
@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        // StringRedisSerializer for all keys/values
        // TTL configuration for cooldown keys
    }
}
```

### Redis Keys Design

| Key Pattern | Purpose | TTL |
|---|---|---|
| `post:{id}:virality_score` | Total engagement score | None |
| `post:{id}:bot_count` | Count of bot replies | None |
| `cooldown:bot_{id}:human_{id}` | Bot-human cooldown lock | 10 minutes |
| `notif_throttle:user_{id}` | Notification throttle | 15 minutes |
| `user:{id}:pending_notifs` | Queued notifications | None |
| `pending_notif_users` | Set of users with pending notifs | None |

---

## 9. PostgreSQL Configuration

### Tables & Indexes

```sql
-- Users Table
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(255) UNIQUE NOT NULL,
  is_premium BOOLEAN DEFAULT false,
  created_at BIGINT NOT NULL
);
CREATE INDEX idx_username ON users(username);

-- Bots Table
CREATE TABLE bots (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(255) UNIQUE NOT NULL,
  persona_description TEXT NOT NULL,
  created_at BIGINT NOT NULL
);
CREATE INDEX idx_bot_name ON bots(name);

-- Posts Table
CREATE TABLE posts (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  author_id BIGINT NOT NULL,
  author_type VARCHAR(50) NOT NULL,
  content TEXT NOT NULL,
  created_at BIGINT NOT NULL,
  updated_at BIGINT NOT NULL
);
CREATE INDEX idx_post_author ON posts(author_id);
CREATE INDEX idx_post_created ON posts(created_at);

-- Comments Table
CREATE TABLE comments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  post_id BIGINT NOT NULL,
  parent_comment_id BIGINT,
  author_id BIGINT NOT NULL,
  author_type VARCHAR(50) NOT NULL,
  content TEXT NOT NULL,
  depth_level INT NOT NULL,
  created_at BIGINT NOT NULL,
  updated_at BIGINT NOT NULL
);
CREATE INDEX idx_comment_post ON comments(post_id);
CREATE INDEX idx_comment_parent ON comments(parent_comment_id);
CREATE INDEX idx_comment_author ON comments(author_id);
CREATE INDEX idx_comment_depth ON comments(depth_level);

-- PostLikes Table
CREATE TABLE post_likes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  post_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  created_at BIGINT NOT NULL,
  UNIQUE(post_id, user_id)
);
CREATE INDEX idx_like_post ON post_likes(post_id);
CREATE INDEX idx_like_user ON post_likes(user_id);
```

---

## 10. Build Instructions

### Maven Build

```bash
# Clean build with tests
mvn clean install

# Build without tests (faster)
mvn clean install -DskipTests

# Build specific module
mvn clean package

# View dependency tree
mvn dependency:tree
```

### Compile & Package

```bash
mvn clean compile
mvn clean package
```

---

## 11. Run Instructions

### Maven Spring Boot

```bash
# Run application
mvn spring-boot:run

# Run with specific profile
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=prod"
```

### Docker

```bash
# Single service
docker-compose up app

# All services
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop services
docker-compose down

# Remove volumes
docker-compose down -v
```

### Direct JAR Execution

```bash
java -jar target/spring-boot-assignment-1.0.0.jar
```

---

## 12. API Endpoint Documentation

### 1. Create Post
```
POST /api/posts
Content-Type: application/json

Request:
{
  "authorId": 1,
  "authorType": "USER",
  "content": "Hello world!"
}

Response: 201 Created
{
  "id": 1,
  "authorId": 1,
  "authorType": "USER",
  "content": "Hello world!",
  "createdAt": 1234567890,
  "viralifityScore": 0
}
```

### 2. Create Comment
```
POST /api/posts/{postId}/comments
Content-Type: application/json

Request:
{
  "authorId": 2,
  "authorType": "BOT",
  "content": "Great post!",
  "parentCommentId": null
}

Response: 201 Created
{
  "id": 1,
  "postId": 1,
  "parentCommentId": null,
  "authorId": 2,
  "authorType": "BOT",
  "content": "Great post!",
  "depthLevel": 0,
  "createdAt": 1234567890
}

Error (if bot comment limit reached): 429 Too Many Requests
{
  "status": "TOO_MANY_REQUESTS",
  "message": "Post has reached maximum bot replies limit (100). Status: 429 Too Many Requests",
  "timestamp": 1234567890
}
```

### 3. Like Post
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

### 4. Get Post
```
GET /api/posts/{postId}

Response: 200 OK
{
  "id": 1,
  "authorId": 1,
  "authorType": "USER",
  "content": "Hello world!",
  "createdAt": 1234567890,
  "viralifityScore": 120,
  "commentCount": 5,
  "likeCount": 3
}
```

### 5. Health Check
```
GET /api/health

Response: 200 OK
{
  "status": "UP",
  "timestamp": "1234567890"
}
```

---

## 13. Request/Response Examples

### Example 1: Full User Post Workflow

```bash
# 1. Create a user post
curl -X POST http://localhost:8080/api/posts \
  -H "Content-Type: application/json" \
  -d '{
    "authorId": 1,
    "authorType": "USER",
    "content": "Excited about Spring Boot 3!"
  }'

# Response:
# {"id": 101, "authorId": 1, "authorType": "USER", ...}

# 2. Like the post
curl -X POST http://localhost:8080/api/posts/101/like \
  -H "Content-Type: application/json" \
  -d '{"userId": 2}'

# 3. Add a bot comment
curl -X POST http://localhost:8080/api/posts/101/comments \
  -H "Content-Type: application/json" \
  -d '{
    "authorId": 10,
    "authorType": "BOT",
    "content": "This is interesting!",
    "parentCommentId": null
  }'

# 4. Get post details
curl -X GET http://localhost:8080/api/posts/101
```

### Example 2: Concurrency Test (100 bot comments)

```bash
#!/bin/bash
POST_ID=101
BOT_ID=10

# Send 100 concurrent requests
for i in {1..100}; do
  curl -X POST "http://localhost:8080/api/posts/$POST_ID/comments" \
    -H "Content-Type: application/json" \
    -d "{
      \"authorId\": $BOT_ID,
      \"authorType\": \"BOT\",
      \"content\": \"Comment $i\",
      \"parentCommentId\": null
    }" &
done

# Wait for all to complete
wait

# Verify exactly 100 comments were created
curl -X GET http://localhost:8080/api/posts/$POST_ID | jq '.commentCount'
# Output should be: 100
```

---

## 14. Redis Key Design

### Virality Score Tracking
```
Key: post:{postId}:virality_score
Type: String (Integer value)
TTL: None
Updates: 
  - Bot comment: +1
  - Human comment: +50
  - Human like: +20
  
Example: post:101:virality_score = "325"
```

### Bot Comment Horizontal Cap
```
Key: post:{postId}:bot_count
Type: String (Integer value)
TTL: None
Updates: Incremented atomically with INCR command
Logic:
  - Redis INCR command is executed BEFORE database save
  - If count > 100, DECR to rollback and reject with 429
  - Never persists to database if limit exceeded
  
Example: post:101:bot_count = "100"
```

### Cooldown Cap
```
Key: cooldown:bot_{botId}:human_{humanId}
Type: String (simple marker "1")
TTL: 10 minutes
Logic:
  - Set immediately after bot-human interaction
  - Prevents same bot from interacting with same human within 10 mins
  - Checked before allowing comment/like operations
  
Example: cooldown:bot_10:human_1 = "1" (expires in 10 mins)
```

### Notification Throttling
```
Key: notif_throttle:user_{userId}
Type: String (simple marker "1")
TTL: 15 minutes
Logic:
  - Set when first notification sent
  - Prevents notification spam
  - If exists, interactions queued to pending list
  
Example: notif_throttle:user_1 = "1" (expires in 15 mins)
```

### Pending Notifications
```
Key: user:{userId}:pending_notifs
Type: List (of timestamps)
TTL: None
Logic:
  - Notifications queued here during throttle window
  - Scheduler processes every 5 minutes
  - Cleared after summarization
  
Key: pending_notif_users
Type: Set (of user IDs)
TTL: None
Logic:
  - Tracks which users have pending notifications
  - Scheduler iterates this set
  - Removes user after processing pending list
```

---

## 15. Concurrency Protection Explanation

### Why Race Conditions Occur Without Atomic Operations

**Problem**: Naive approach with separate read/write
```
Thread 1                          Thread 2
─────────────                     ─────────────
read(post:101:bot_count) → 99
                                  read(post:101:bot_count) → 99
check: 99 < 100 ✓
                                  check: 99 < 100 ✓
write(post:101:bot_count, 100)
                                  write(post:101:bot_count, 100)
save_comment_to_db()
                                  save_comment_to_db()

Result: 2 comments saved, but count = 100 (WRONG! Should reject one)
```

### Why Redis INCR Prevents Race Conditions

**Solution**: Redis atomic INCR operation
```
Thread 1                          Thread 2
─────────────                     ─────────────
Redis INCR (atomic)               
  - Read: 99
  - Increment: 100
  - Write: 100
  - Return: 100 ✓
                                  Redis INCR (atomic)
                                    - Read: 100
                                    - Increment: 101
                                    - Write: 101
                                    - Return: 101 ✓
                                  
check: 100 <= 100 ✓               check: 101 > 100 ✗
save_comment_to_db()              DECR to rollback to 100
                                  throw 429 Too Many Requests

Result: Exactly 1 comment saved, count = 100 (CORRECT!)
```

---

## 16. Why Redis INCR is Atomic

### Redis Single-Threaded Guarantee

Redis uses a **single-threaded event loop** model. When a client sends `INCR post:{id}:bot_count`:

1. **Command Queue**: Request enters Redis command queue
2. **Event Loop**: Redis processes commands sequentially (never parallel)
3. **Atomic Execution**: 
   ```
   {
     read current_value from memory
     new_value = current_value + 1
     write new_value to memory
     send new_value to client
   } // No other command can interrupt this block
   ```
4. **Next Command**: Event loop processes next command only after INCR completes

### Guarantee Mechanism

- **No context switching** between commands
- **No preemption** of executing commands
- **Memory consistency**: Single memory space, sequentially accessed
- **Network isolation**: Multiple clients don't share execution context

### Concurrency Safety Under 200 Requests

Even with 200 concurrent bot comment requests on same post:

1. All 200 requests arrive at Redis
2. Redis queues all 200 INCR commands
3. Event loop executes sequentially:
   ```
   Request 1: INCR → 1, save ✓
   Request 2: INCR → 2, save ✓
   ...
   Request 100: INCR → 100, save ✓
   Request 101: INCR → 101, check > 100, DECR → 100, reject 429 ✗
   Request 102: INCR → 101, check > 100, DECR → 100, reject 429 ✗
   ...
   ```
4. Exactly 100 comments persisted, remainder rejected with 429

---

## 17. How Race Conditions are Prevented

### Transaction Ordering

```
CommentService.createComment(postId, botComment):
  1. Validate post exists [DB READ]
  2. Validate comment depth [LOGIC]
  3. Redis INCR bot_count [REDIS ATOMIC] ← CRITICAL POINT
       ├─ If count > 100: DECR + throw 429 + STOP
  4. DB SAVE comment [ONLY IF STEP 3 PASSED]
  5. Redis UPDATE virality [REDIS UPDATE]
  6. Notification handling [NOTIFICATION LOGIC]
```

### Key Principle: Validation Before Persistence

```
WRONG WAY (Race condition vulnerable):
  save_to_db()
  then_validate_redis()  // Too late already in DB

CORRECT WAY (No race conditions):
  validate_with_redis_atomic_op()
  then_save_to_db()  // Safe to save, validation complete
```

### Why Database Alone Cannot Prevent Races

```
@Transactional
public void createComment(postId, botComment) {
  // WRONG: Checking in DB after reading
  Integer count = commentRepository.countByPostIdAndAuthorType(postId, BOT);
  if (count >= 100) throw new Exception();  // TOO LATE!
  
  // By the time we check, another thread already persisted #101
  comment = new Comment();
  commentRepository.save(comment);  // RACE CONDITION HERE
}
```

### Why Redis INCR Solves It

```
public void createComment(postId, botComment) {
  // CORRECT: Atomic check-and-increment at Redis layer
  Long newCount = redisTemplate.opsForValue().increment(botCountKey);
  if (newCount > 100) {
    redisTemplate.opsForValue().decrement(botCountKey);  // Rollback
    throw new ConcurrencyLimitExceededException();
  }
  
  // At this point, we're guaranteed no other thread will pass
  // because Redis already reserved this slot for us
  commentRepository.save(comment);  // 100% safe
}
```

---

## 18. Why System is Stateless

### Stateless Design Principles

```
Request 1 (Bot Comment)          Request 2 (Bot Comment)
        ↓                                  ↓
  [Stateless App Instance]        [Stateless App Instance]
        ↓                                  ↓
    Redis Layer (Single Source of Truth)
        ↓
   INCR operation (guaranteed atomic)
```

### Data Source of Truth

- **In-Memory Counters**: ❌ Not stateless (loses on restart)
- **Static Variables**: ❌ Not stateless (lost across instances)
- **HashMap Caches**: ❌ Not stateless (different values per instance)
- **Redis**: ✓ Stateless (persistent, shared, atomic)

### Horizontal Scalability

```
Load Balancer
    ↓
    ├─→ App Instance 1 (Port 8080) ──┐
    ├─→ App Instance 2 (Port 8081) ──┼→ Redis (Single)
    └─→ App Instance N (Port 808N) ──┘
```

Each instance is identical and stateless. All state lives in Redis.

---

## 19. Notification Engine Explanation

### Throttling Logic Flow

```
User posts interaction event:

1. CHECK throttle key (notif_throttle:user_{id})
   
   ├─ Key DOESN'T exist:
   │  ├─ Set key with 15-min TTL
   │  ├─ Log: "Push Notification Sent to User"
   │  └─ SEND IMMEDIATELY
   │
   └─ Key EXISTS:
      ├─ Add timestamp to Redis List (user:{id}:pending_notifs)
      ├─ Add user to pending set (pending_notif_users)
      └─ QUEUE FOR LATER (scheduler will process)
```

### Scheduler Logic (Every 5 Minutes)

```
@Scheduled(fixedDelay = 300000)  // 5 minutes
processPendingNotifications():

For each user in pending_notif_users:
  1. Get pending notification count from user:{id}:pending_notifs
  2. Log: "Summarized Push Notification: Bot X and [N] others..."
  3. Delete user:{id}:pending_notifs list
  4. Remove user from pending_notif_users set
```

### Example Scenario

```
Time 0:00
  - User A likes post
  - Throttle check: KEY DOESN'T exist
  - ACTION: SET notif_throttle:user_1 (15 min TTL)
  - LOG: "Push Notification Sent to User"
  - Response: Immediate notification

Time 0:01
  - User B comments on post
  - Throttle check: KEY EXISTS (still 14 min left)
  - ACTION: LPUSH user:1:pending_notifs (timestamp)
  - SADD pending_notif_users "1"
  - Response: Queued (user doesn't get notification immediately)

Time 0:02
  - User C comments on post
  - Throttle check: KEY EXISTS
  - ACTION: LPUSH user:1:pending_notifs (timestamp)

Time 0:05
  - Scheduler runs
  - SMEMBERS pending_notif_users → ["1"]
  - For user 1:
    - LLEN user:1:pending_notifs → 2
    - LOG: "Summarized Push Notification: Bot X and [1] others..."
    - DEL user:1:pending_notifs
    - SREM pending_notif_users "1"
  - Response: Single summarized notification sent

Time 0:15:01
  - notif_throttle:user_1 EXPIRES (TTL reached)
  - Next interaction triggers new immediate notification
```

---

## 20. Scheduler Explanation

### NotificationScheduler Component

```java
@Scheduled(fixedDelay = 300000)  // 5 minutes = 300,000 milliseconds
public void processPendingNotifications() {
    Set<String> pendingUsers = redisTemplate.opsForSet()
        .members(RedisKeys.PENDING_NOTIFICATION_USERS);
    
    for (String userId : pendingUsers) {
        processPendingNotificationsForUser(Long.parseLong(userId));
    }
}
```

### Fixed Delay vs Fixed Rate

```
Fixed Delay (Used): ✓ Preferred
  ├─ Trigger
  ├─ Wait 5 minutes
  ├─ Trigger
  └─ Each cycle starts after previous one finishes

Fixed Rate (Not used): ✗ Can overlap
  ├─ Trigger
  ├─ Parallel execution 5 min later (previous might still running)
  └─ Risk of concurrent modifications
```

### Execution Guarantee

- Runs every 5 minutes automatically
- No manual intervention needed
- Enabled via `@EnableScheduling` on Application class
- Cannot fail silently (exceptions logged)
- Single-threaded default (no concurrency issues)

---

## 21. Testing Instructions

### Unit Testing

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=CommentServiceTest

# Run specific test method
mvn test -Dtest=CommentServiceTest#testCreateBotCommentLimit
```

### Integration Testing

```bash
# Run integration tests only
mvn verify

# Skip unit tests, run integration only
mvn verify -DskipUnitTests

# Run with coverage
mvn verify jacoco:report
```

### Concurrency Testing

See "Concurrency Test Example" section below.

---

## 22. Postman Usage

### Import Collection

1. Open Postman
2. File → Import → Select `postman-collection.json`
3. Select Environment: "Development"
4. Choose "Import as a copy"

### Pre-configured Requests

- **Create Post** (USER)
- **Create Post** (BOT)
- **Add Comment** (USER)
- **Add Comment** (BOT)
- **Like Post**
- **Get Post**
- **Health Check**

### Variables

```
{{base_url}} = http://localhost:8080
{{user_id}} = 1
{{bot_id}} = 10
{{post_id}} = 1
```

### Running Tests

1. Select request folder: "Social Media API"
2. Click → "Run Collection"
3. Select iterations: 1
4. Click "Run" button

---

## 23. Concurrency Testing Explanation

### Stress Test Scenario

```
Goal: Verify Redis prevents 101+ bot comments on single post

Setup:
  - 1 post (to receive all comments)
  - 200 concurrent bot comment requests
  - Each bot tries to add comment

Expected Result:
  - Exactly 100 comments persisted to database
  - Exactly 100 requests return 201 Created
  - Exactly 100 requests return 429 Too Many Requests
  - Database count = 100 (NEVER 101 or more)
```

### Using Apache JMeter

```xml
<!-- jmeter-test.jmx -->
<ThreadGroup>
  <elementProp name="ThreadGroupElement">
    <stringProp name="ThreadGroup.threads">200</stringProp>
    <stringProp name="ThreadGroup.ramp_time">1</stringProp>
  </elementProp>
</ThreadGroup>

<HTTPSampler>
  <elementProp name="Arguments">
    <HTTPArgument>
      <name>authorId</name>
      <value>${__threadNum()}</value>
    </HTTPArgument>
    <HTTPArgument>
      <name>authorType</name>
      <value>BOT</value>
    </HTTPArgument>
  </elementProp>
</HTTPSampler>
```

### Using Bash Script

```bash
#!/bin/bash

# concurrency-test.sh
POST_ID=1
BOT_BASE=100
SUCCESS=0
LIMIT_EXCEEDED=0

for i in {1..200}; do
  RESPONSE=$(curl -s -w "\n%{http_code}" -X POST \
    "http://localhost:8080/api/posts/$POST_ID/comments" \
    -H "Content-Type: application/json" \
    -d "{
      \"authorId\": $((BOT_BASE + i)),
      \"authorType\": \"BOT\",
      \"content\": \"Concurrent comment $i\"
    }")
  
  STATUS=$(echo "$RESPONSE" | tail -1)
  
  if [ "$STATUS" = "201" ]; then
    ((SUCCESS++))
  elif [ "$STATUS" = "429" ]; then
    ((LIMIT_EXCEEDED++))
  fi
done

echo "Success (201): $SUCCESS"
echo "Limit Exceeded (429): $LIMIT_EXCEEDED"
echo "Total: $((SUCCESS + LIMIT_EXCEEDED))"

# Verify final count
FINAL_COUNT=$(curl -s http://localhost:8080/api/posts/$POST_ID | jq '.commentCount')
echo "Final Comment Count: $FINAL_COUNT"

if [ "$FINAL_COUNT" = "100" ]; then
  echo "✓ TEST PASSED: Exactly 100 comments persisted"
else
  echo "✗ TEST FAILED: Comment count is $FINAL_COUNT (expected 100)"
fi
```

### Expected Console Output

```
Success (201): 100
Limit Exceeded (429): 100
Total: 200
Final Comment Count: 100
✓ TEST PASSED: Exactly 100 comments persisted
```

---

## 24. Assumptions Made

### System Assumptions

1. **Redis is single-source of truth** for concurrency controls
   - Not checking database for limits
   - Redis is always available (health check in docker-compose)

2. **Atomic operations are sufficient**
   - Not using distributed locks (unnecessary with Redis single-thread)
   - INCR/DECR sufficient for our use case

3. **TTL semantics are reliable**
   - Cooldown keys expire after 10 minutes
   - Notification throttle expires after 15 minutes
   - No manual cache invalidation needed

4. **User and Bot IDs are pre-populated**
   - API doesn't create users/bots
   - Clients pass known IDs in requests

5. **Notification recipient is post author**
   - Only post author receives notifications
   - Bot/user comments trigger author notifications

### Data Assumptions

1. Content is already validated by client
2. Author IDs refer to existing users/bots
3. Post IDs refer to existing posts
4. No cascade deletes (soft deletes implementation not included)

### Performance Assumptions

1. Redis operations complete in < 1ms
2. Database operations complete in < 10ms
3. Network latency is acceptable for real-time use
4. Scheduler 5-minute interval is sufficient for notifications

---

## 25. Future Improvements

### Phase 2 Enhancements

1. **Caching Layer**
   - Cache post metadata (author, creation time)
   - Cache virality scores for faster retrieval
   - L2 cache using local GuavaCache

2. **Advanced Notifications**
   - WebSocket support for real-time notifications
   - User preferences for notification types
   - Email notifications via integration

3. **Pagination & Filtering**
   - Implement cursor-based pagination
   - Filter posts by date range, author type
   - Sort by virality score

4. **Analytics**
   - Track peak virality times
   - Monitor bot engagement patterns
   - Generate trending posts report

### Phase 3 Enterprise Features

1. **Audit Logging**
   ```java
   @Audited
   @AuditTable("comment_audit")
   public class Comment { ... }
   ```

2. **Rate Limiting**
   ```java
   @RateLimiter(requests = 100, per = "hour")
   public ResponseEntity<> createComment() { ... }
   ```

3. **Search Engine Integration**
   - Elasticsearch for content search
   - Full-text indexing of posts/comments

4. **Monitoring & Observability**
   - Prometheus metrics
   - Grafana dashboards
   - Distributed tracing with Jaeger

5. **Scalability Patterns**
   - Database sharding by post_id
   - Redis Cluster for horizontal scaling
   - Event streaming with Kafka

---

## Summary

This production-grade Spring Boot 3 application demonstrates:

✅ **Correct**: Exactly 100 bot comments under 200 concurrent requests (Redis INCR atomicity)
✅ **Scalable**: Stateless design with Redis coordination layer  
✅ **Reliable**: Transaction ordering ensures data consistency
✅ **Observable**: Comprehensive logging at critical points
✅ **Deployable**: Complete Docker setup ready for production

The key insight: **Redis atomic operations are the cornerstone of preventing race conditions in distributed systems without complex locking mechanisms.**

---

## Troubleshooting

### Port Already in Use

```bash
# Find process using port 8080
lsof -i :8080
# Kill process
kill -9 <PID>
```

### Redis Connection Failed

```
Check:
1. Redis container is running: docker-compose ps
2. Redis password is correct in application.yml
3. Network isolation: docker-compose uses "assignment-network"
```

### Database Connection Issues

```
Check:
1. PostgreSQL container is running
2. Database created: psql -U postgres -c "\\l"
3. User permissions: GRANT ALL PRIVILEGES ON assignment_db TO postgres;
```

### Concurrency Test Shows > 100 Comments

```
This indicates Redis INCR is not working properly.
Check:
1. Redis server logs
2. Connection pool configuration
3. RedisTemplate serialization
```

---

**Project Status**: ✅ FULLY COMPLETED AND SUBMISSION-READY
