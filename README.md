# CodeSync — Real-Time Collaborative Code Editor

A production-ready backend for a real-time collaborative code editor, similar to Google Docs but for code. Built with Spring Boot, WebSocket, Redis Pub/Sub, Docker, and deployed on AWS ECS.

## Architecture

```
┌─────────────┐     WebSocket      ┌──────────────────┐
│   Client A  │ ◄────────────────► │                  │
└─────────────┘                    │  ECS Instance 1  │
                                   │  (Spring Boot)   │
┌─────────────┐     WebSocket      │                  │
│   Client B  │ ◄────────────────► │                  │
└─────────────┘                    └────────┬─────────┘
                                            │
                                     Redis PUBLISH
                                            │
                                   ┌────────▼─────────┐
                                   │      Redis        │
                                   │    Pub/Sub        │
                                   └────────┬─────────┘
                                            │
                                     Redis SUBSCRIBE
                                            │
                                   ┌────────▼─────────┐
                                   │  ECS Instance 2  │
                                   │  (Spring Boot)   │     WebSocket
                                   │                  │ ◄────────────── Client C
                                   └──────────────────┘
```

When a user edits code, the change travels through WebSocket to the backend, gets published to a Redis channel, and is immediately broadcast to all other ECS instances — which forward it to their connected clients. This ensures sub-100ms sync across any number of horizontally scaled instances.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend Framework | Spring Boot 3.3 |
| Real-time Communication | WebSocket (Spring WebSocket) |
| Message Broker | Redis Pub/Sub |
| Authentication | JWT (JSON Web Tokens) |
| Database | JPA/Hibernate + H2 (dev) / AWS RDS (prod) |
| Containerization | Docker (multi-stage build) |
| Orchestration | AWS ECS (Fargate) |
| CI/CD | GitHub Actions |

## Features

- **Real-time collaboration** — Multiple users edit the same document simultaneously with synchronization latency under 100ms
- **Horizontal scaling** — Redis Pub/Sub fans out messages across all ECS container instances
- **JWT Authentication** — Stateless auth; register, login, and receive a token to access protected endpoints
- **Session management** — Create named sessions with a shareable ID; join by connecting to the WebSocket endpoint
- **Persistent storage** — Session content is periodically saved to the database so code is never lost
- **Docker-ready** — Multi-stage Dockerfile produces a minimal ~180MB image; docker-compose for local dev

## Getting Started

### Prerequisites
- Java 17+
- Docker + Docker Compose

### Run locally with Docker Compose

```bash
git clone https://github.com/YOUR_USERNAME/codesync.git
cd codesync
docker-compose up
```

This starts both Redis and the Spring Boot app. The API is available at `http://localhost:8080`.

### Run locally without Docker

Start Redis first:
```bash
docker run -d -p 6379:6379 redis:7-alpine
```

Then run the app:
```bash
./mvnw spring-boot:run
```

## API Reference

### Authentication

**Register**
```
POST /api/auth/register
Content-Type: application/json

{
  "username": "alice",
  "email": "alice@example.com",
  "password": "secret123"
}
```

**Login**
```
POST /api/auth/login
Content-Type: application/json

{
  "username": "alice",
  "password": "secret123"
}
```

Both return:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "alice",
  "email": "alice@example.com"
}
```

### Sessions

All session endpoints require the JWT in the Authorization header:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/sessions` | Create a new collaboration session |
| `GET` | `/api/sessions/{sessionId}` | Get session details and current content |
| `GET` | `/api/sessions/my` | List all sessions you own |
| `PUT` | `/api/sessions/{sessionId}/content` | Persist the latest content |

### WebSocket

Connect to the collaboration WebSocket:
```
ws://localhost:8080/ws/collaboration/{sessionId}
```

Send and receive `EditMessage` JSON:
```json
{
  "sessionId": "550e8400-e29b-41d4-a716-446655440000",
  "username": "alice",
  "content": "public class Main { ... }",
  "type": "EDIT",
  "cursorPosition": 42
}
```

Message types: `EDIT`, `JOIN`, `LEAVE`, `CURSOR`

## Deployment (AWS ECS)

The GitHub Actions pipeline (`/.github/workflows/deploy.yml`) automates the full cycle on every push to `main`:

1. Build and test with Maven
2. Build Docker image and push to Amazon ECR
3. Trigger a new ECS deployment with `aws ecs update-service --force-new-deployment`
4. Wait for the service to stabilize

Required GitHub secrets: `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`

In ECS, the following environment variables configure the app:

| Variable | Description |
|---|---|
| `REDIS_HOST` | ElastiCache endpoint |
| `REDIS_PORT` | Redis port (default 6379) |
| `REDIS_PASSWORD` | Redis auth token |
| `JWT_SECRET` | Secret key for signing JWTs (min 256-bit) |

## Project Structure

```
src/main/java/com/shivang/codesync/
├── CodesyncApplication.java       # Entry point
├── config/
│   ├── RedisConfig.java           # Redis Pub/Sub beans
│   ├── SecurityConfig.java        # JWT + endpoint authorization
│   └── WebSocketConfig.java       # WebSocket endpoint registration
├── controller/
│   ├── AuthController.java        # POST /api/auth/register|login
│   ├── SessionController.java     # CRUD for collaboration sessions
│   └── GlobalExceptionHandler.java
├── dto/
│   ├── AuthDto.java               # Request/response shapes for auth
│   └── SessionDto.java            # Request/response shapes for sessions
├── handler/
│   └── EditorSocketHandler.java   # WebSocket message handling + broadcast
├── model/
│   ├── User.java                  # JPA entity
│   ├── CollaborationSession.java  # JPA entity
│   └── EditMessage.java           # WebSocket + Redis message payload
├── repository/
│   ├── UserRepository.java
│   └── SessionRepository.java
├── security/
│   ├── JwtAuthFilter.java         # Validates JWT on every request
│   └── JwtUtils.java              # Generate + validate JWT tokens
└── service/
    ├── AuthService.java            # Register + login logic
    ├── SessionService.java         # Session CRUD logic
    ├── RedisMessagePublisher.java  # Publishes edits to Redis channel
    ├── RedisMessageSubscriber.java # Receives edits from Redis channel
    └── UserDetailsServiceImpl.java # Spring Security user loading
```
