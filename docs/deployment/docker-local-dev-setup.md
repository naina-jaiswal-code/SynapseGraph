# Docker & Local Development Setup

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. Prerequisites

| Requirement | Minimum Version | Purpose |
|-------------|-----------------|---------|
| Docker | 24.0+ | Container runtime |
| Docker Compose | 2.20+ (V2 plugin) | Multi-container orchestration |
| Java JDK | 21 (LTS) | Backend local development |
| Node.js | 20 (LTS) | Frontend local development |
| pnpm | 9.0+ | Frontend package manager |
| Maven | 3.9+ | Backend build tool |
| Git | 2.40+ | Version control |

### Verify Prerequisites

```bash
docker --version          # Docker version 24.0+
docker compose version    # Docker Compose version v2.20+
java --version            # openjdk version "21"
node --version            # v20+
pnpm --version            # 9.0+
mvn --version             # Apache Maven 3.9+
git --version             # git version 2.40+
```

---

## 2. Quick Start

```bash
# 1. Clone the repository
git clone <repo-url> SynapseGraph
cd SynapseGraph

# 2. Copy environment template
cp .env.example .env

# 3. Edit .env with your values (or use defaults for local dev)
# - Generate JWT secrets: openssl rand -base64 48

# 4. Start all services
docker compose up -d

# 5. Verify services are healthy
docker compose ps

# 6. Access the application
# Frontend:     http://localhost:3000
# Backend API:  http://localhost:8080/api/v1
# Swagger UI:   http://localhost:8080/swagger-ui.html
# AI Service:   http://localhost:8000/actuator/health
# PostgreSQL:   localhost:5432
# Redis:        localhost:6379
# Ollama:       http://localhost:11434
```

---

## 3. Docker Compose Configuration

### 3.1 Service Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   docker compose                        │
│                                                         │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────┐  │
│  │ frontend │  │ backend  │  │ ai-service│  │ollama  │  │
│  │ :3000    │  │ :8080    │  │ :8000     │  │ :11434 │  │
│  │          │  │          │  │           │  │        │  │
│  └──────────┘  └────┬─────┘  └─────┬─────┘  └────────┘  │
│                     │              │                     │
│                ┌────┴────┐   ┌─────┴──────┐              │
│                │postgres │   │   redis    │              │
│                │ :5432   │   │   :6379    │              │
│                └─────────┘   └────────────┘              │
│                                                         │
│                ┌──────────┐                              │
│                │ mailhog  │  (email testing)             │
│                │ :8025    │                              │
│                └──────────┘                              │
└─────────────────────────────────────────────────────────┘
```

### 3.2 docker-compose.yml

```yaml
version: "3.9"

name: synapsegraph

services:
  # ─── Databases ──────────────────────────────────────────
  postgres:
    image: postgres:16-alpine
    container_name: sg-postgres
    restart: unless-stopped
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-synapsegraph}
      POSTGRES_USER: ${POSTGRES_USER:-synapsegraph}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-synapsegraph_dev}
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./database/seed:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER:-synapsegraph}"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - sg-network

  redis:
    image: redis:7.2-alpine
    container_name: sg-redis
    restart: unless-stopped
    command: redis-server --appendonly yes --maxmemory 256mb --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - sg-network

  # ─── AI Model (Local LLM) ──────────────────────────────
  ollama:
    image: ollama/ollama:latest
    container_name: sg-ollama
    restart: unless-stopped
    ports:
      - "11434:11434"
    volumes:
      - ollama_data:/root/.ollama
    healthcheck:
      test: ["CMD-SHELL", "curl -sf http://localhost:11434/api/tags || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 3
    networks:
      - sg-network

  # ─── Email Testing ──────────────────────────────────────
  mailhog:
    image: mailhog/mailhog:latest
    container_name: sg-mailhog
    restart: unless-stopped
    ports:
      - "1025:1025"   # SMTP
      - "8025:8025"   # Web UI
    networks:
      - sg-network

  # ─── Backend ────────────────────────────────────────────
  backend:
    build:
      context: ./apps/backend
      dockerfile: Dockerfile
    container_name: sg-backend
    restart: unless-stopped
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_healthy
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/${POSTGRES_DB:-synapsegraph}
      SPRING_DATASOURCE_USERNAME: ${POSTGRES_USER:-synapsegraph}
      SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD:-synapsegraph_dev}
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
      AI_SERVICE_URL: http://ai-service:8000
      JWT_ACCESS_SECRET: ${JWT_ACCESS_SECRET}
      JWT_REFRESH_SECRET: ${JWT_REFRESH_SECRET}
      MAIL_HOST: mailhog
      MAIL_PORT: 1025
    ports:
      - "8080:8080"
    networks:
      - sg-network

  # ─── AI Service ─────────────────────────────────────────
  ai-service:
    build:
      context: ./apps/ai-service
      dockerfile: Dockerfile
    container_name: sg-ai-service
    restart: unless-stopped
    depends_on:
      redis:
        condition: service_healthy
      ollama:
        condition: service_healthy
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
      AI_PROVIDER: ollama
      OLLAMA_BASE_URL: http://ollama:11434
      OLLAMA_MODEL: ${OLLAMA_MODEL:-qwen2.5:14b}
      BACKEND_API_URL: http://backend:8080/api/v1
    ports:
      - "8000:8000"
    networks:
      - sg-network

  # ─── Frontend ───────────────────────────────────────────
  frontend:
    build:
      context: ./apps/frontend
      dockerfile: Dockerfile
    container_name: sg-frontend
    restart: unless-stopped
    depends_on:
      - backend
    environment:
      NEXT_PUBLIC_API_URL: http://localhost:8080/api/v1
    ports:
      - "3000:3000"
    networks:
      - sg-network

volumes:
  postgres_data:
  redis_data:
  ollama_data:

networks:
  sg-network:
    driver: bridge
```

---

## 4. Environment Variables

### 4.1 `.env.example`

```bash
# ─── PostgreSQL ──────────────────────────────────────────
POSTGRES_DB=synapsegraph
POSTGRES_USER=synapsegraph
POSTGRES_PASSWORD=synapsegraph_dev

# ─── JWT Secrets (generate with: openssl rand -base64 48) ─
JWT_ACCESS_SECRET=change-me-access-secret-min-48-chars-please-xxxx
JWT_REFRESH_SECRET=change-me-refresh-secret-min-48-chars-please-xxx

# ─── AI / LLM ────────────────────────────────────────────
OLLAMA_MODEL=qwen2.5:14b

# ─── Frontend ────────────────────────────────────────────
NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1

# ─── Email (MailHog for local dev) ───────────────────────
MAIL_HOST=mailhog
MAIL_PORT=1025
MAIL_USERNAME=
MAIL_PASSWORD=
MAIL_FROM=noreply@synapsegraph.local

# ─── Production-only (leave empty for local dev) ─────────
OPENAI_API_KEY=
ANTHROPIC_API_KEY=
```

---

## 5. Local Development Without Docker (Hot Reload)

For active development with hot reload, run services individually:

### 5.1 Start Infrastructure Only

```bash
# Start only databases and Ollama
docker compose up -d postgres redis ollama mailhog

# Pull the LLM model (first time only, ~9GB download)
docker exec sg-ollama ollama pull qwen2.5:14b
```

### 5.2 Run Backend (Hot Reload)

```bash
cd apps/backend

# Create application-dev.yml overrides if needed
# Run with Maven Spring Boot plugin
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Backend runs at `http://localhost:8080`.

### 5.3 Run AI Service (Hot Reload)

```bash
cd apps/ai-service
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

AI Service runs at `http://localhost:8000`.

### 5.4 Run Frontend (Hot Reload)

```bash
cd apps/frontend
pnpm install
pnpm dev
```

Frontend runs at `http://localhost:3000`.

---

## 6. Ollama Setup

### 6.1 Pull Models

```bash
# Recommended model (good balance of quality and speed)
docker exec sg-ollama ollama pull qwen2.5:14b

# Alternative: smaller model for lower-resource machines
docker exec sg-ollama ollama pull llama3.1:8b

# Alternative: DeepSeek (strong reasoning)
docker exec sg-ollama ollama pull deepseek-r1:14b
```

### 6.2 Verify Ollama

```bash
# Check Ollama is running
curl http://localhost:11434/api/tags

# Test a completion
curl http://localhost:11434/api/generate -d '{
  "model": "qwen2.5:14b",
  "prompt": "Hello, who are you?",
  "stream": false
}'
```

### 6.3 GPU Support (Optional)

For GPU-accelerated inference, add GPU support to the Ollama service:

```yaml
ollama:
  image: ollama/ollama:latest
  deploy:
    resources:
      reservations:
        devices:
          - driver: nvidia
            count: 1
            capabilities: [gpu]
```

---

## 7. Database Management

### 7.1 Connect to PostgreSQL

```bash
# Via Docker
docker exec -it sg-postgres psql -U synapsegraph -d synapsegraph

# Via local psql client
psql -h localhost -U synapsegraph -d synapsegraph
```

### 7.2 Run Migrations Manually

```bash
# Migrations run automatically on backend startup (Flyway)
# To run manually:
docker exec sg-backend java -cp /app/resources/db/migration \
  org.flywaydb.core.cli.Main -url=jdbc:postgresql://postgres:5432/synapsegraph \
  -user=synapsegraph -password=synapsegraph_dev migrate

# Or via Maven:
cd apps/backend
mvn flyway:migrate -Dflyway.url=jdbc:postgresql://localhost:5432/synapsegraph \
  -Dflyway.user=synapsegraph -Dflyway.password=synapsegraph_dev
```

### 7.3 Reset Database

```bash
# Stop and remove volume
docker compose down
docker volume rm synapsegraph_postgres_data

# Start fresh
docker compose up -d postgres
```

### 7.4 Seed Data

```bash
# Seed data is automatically loaded on first PostgreSQL start
# via ./database/seed/ directory mounted to docker-entrypoint-initdb.d

# To re-seed:
docker compose down
docker volume rm synapsegraph_postgres_data
docker compose up -d postgres
```

---

## 8. Redis Management

```bash
# Connect to Redis CLI
docker exec -it sg-redis redis-cli

# Common commands
KEYS *              # List all keys
FLUSHALL            # Clear all data (caution!)
GET session:user:id # Get a specific session
TTL session:user:id # Check TTL on a key
```

---

## 9. Logs

### 9.1 View Logs

```bash
# All services
docker compose logs -f

# Specific service
docker compose logs -f backend
docker compose logs -f frontend
docker compose logs -f ai-service

# Last 100 lines
docker compose logs --tail 100 backend
```

### 9.2 Log Format

Logs are structured JSON in production, readable text in dev:

```json
{
  "timestamp": "2026-07-02T15:30:00.123Z",
  "level": "INFO",
  "logger": "com.synapsegraph.identity.controller.AuthController",
  "message": "User logged in successfully",
  "userId": "uuid",
  "correlationId": "corr-uuid",
  "thread": "http-nio-8080-exec-1"
}
```

---

## 10. Common Commands

```bash
# Start all services
docker compose up -d

# Stop all services
docker compose down

# Stop and remove volumes (full reset)
docker compose down -v

# Rebuild a specific service after code changes
docker compose up -d --build backend

# Rebuild all services
docker compose up -d --build

# View service status
docker compose ps

# View resource usage
docker stats
```

---

## 11. Troubleshooting

### Port Already in Use

```bash
# Find process using port
sudo lsof -i :8080

# Kill the process
kill -9 <PID>
```

### PostgreSQL Won't Start

```bash
# Check logs
docker compose logs postgres

# Common issue: volume permission
docker compose down
docker volume rm synapsegraph_postgres_data
docker compose up -d postgres
```

### Ollama Out of Memory

```bash
# Use a smaller model
docker exec sg-ollama ollama pull llama3.1:8b

# Update .env
OLLAMA_MODEL=llama3.1:8b

# Restart AI service
docker compose restart ai-service
```

### Backend Can't Connect to Database

```bash
# Verify PostgreSQL is healthy
docker compose ps postgres

# Check network
docker exec sg-backend ping postgres

# Verify environment variables
docker exec sg-backend env | grep DATASOURCE
```

### Frontend Can't Reach Backend

```bash
# Verify backend is running
curl http://localhost:8080/actuator/health

# Check frontend environment
docker exec sg-frontend env | grep API_URL

# Ensure NEXT_PUBLIC_API_URL uses localhost (not container name)
# for browser-side requests
```

---

## 12. Dockerfiles

### 12.1 Backend Dockerfile

```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-dev}", "app.jar"]
```

### 12.2 Frontend Dockerfile

```dockerfile
# Dependencies stage
FROM node:20-alpine AS deps
WORKDIR /app
COPY package.json pnpm-lock.yaml ./
RUN corepack enable && pnpm install --frozen-lockfile

# Build stage
FROM node:20-alpine AS builder
WORKDIR /app
COPY --from=deps /app/node_modules ./node_modules
COPY . .
RUN corepack enable && pnpm build

# Runtime stage
FROM node:20-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production
COPY --from=builder /app/.next/standalone ./
COPY --from=builder /app/.next/static ./.next/static
COPY --from=builder /app/public ./public
EXPOSE 3000
CMD ["node", "server.js"]
```

### 12.3 AI Service Dockerfile

```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-dev}", "app.jar"]
```

---

*This document is updated whenever the Docker setup or local development workflow changes.*
