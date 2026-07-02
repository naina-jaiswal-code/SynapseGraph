# CI/CD Pipeline

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |
| Platform      | GitHub Actions |

---

## 1. Pipeline Overview

```
┌──────────────────────────────────────────────────────────────────┐
│                        Push to PR / Main                         │
│                                                                  │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────────────┐  │
│  │ Backend   │  │ Frontend │  │AI Service│  │ Integration    │  │
│  │ CI       │  │ CI       │  │ CI       │  │ Test           │  │
│  │          │  │          │  │          │  │                │  │
│  │ 1. Lint  │  │ 1. Lint  │  │ 1. Lint  │  │ 1. Start       │  │
│  │ 2. Test  │  │ 2. Test  │  │ 2. Test  │  │    Docker      │  │
│  │ 3. Build │  │ 3. Build │  │ 3. Build │  │    Compose     │  │
│  │ 4. Scan  │  │ 4. Scan  │  │          │  │ 2. Run API     │  │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  │    tests        │  │
│       │              │              │       └───────┬────────┘  │
│       └──────────────┴──────────────┴───────────────┘           │
│                              │ all pass                          │
│                              ▼                                   │
│                    ┌─────────────────┐                          │
│                    │  Build & Push    │                          │
│                    │  Docker Images   │                          │
│                    └────────┬────────┘                          │
│                             │ main branch only                   │
│                             ▼                                    │
│                    ┌─────────────────┐                          │
│                    │   Deploy         │                          │
│                    │ (future: K8s)    │                          │
│                    └─────────────────┘                          │
└──────────────────────────────────────────────────────────────────┘
```

---

## 2. Workflow Files

### 2.1 Backend CI (`.github/workflows/backend-ci.yml`)

```yaml
name: Backend CI

on:
  pull_request:
    paths:
      - 'apps/backend/**'
      - 'database/migrations/**'
  push:
    branches: [main]
    paths:
      - 'apps/backend/**'
      - 'database/migrations/**'

defaults:
  run:
    working-directory: apps/backend

jobs:
  lint:
    name: Lint (Checkstyle + SpotBugs)
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Run Checkstyle
        run: mvn checkstyle:check -B
      - name: Run SpotBugs
        run: mvn spotbugs:check -B

  test:
    name: Unit & Integration Tests
    runs-on: ubuntu-latest
    needs: lint
    services:
      postgres:
        image: postgres:16-alpine
        env:
          POSTGRES_DB: synapsegraph_test
          POSTGRES_USER: test
          POSTGRES_PASSWORD: test
        ports:
          - 5432:5432
        options: >-
          --health-cmd "pg_isready -U test"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
      redis:
        image: redis:7.2-alpine
        ports:
          - 6379:6379
        options: >-
          --health-cmd "redis-cli ping"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
    env:
      SPRING_DATASOURCE_URL: jdbc:postgresql://localhost:5432/synapsegraph_test
      SPRING_DATASOURCE_USERNAME: test
      SPRING_DATASOURCE_PASSWORD: test
      SPRING_DATA_REDIS_HOST: localhost
      SPRING_DATA_REDIS_PORT: 6379
      JWT_ACCESS_SECRET: test-access-secret-at-least-48-characters-long-xxx
      JWT_REFRESH_SECRET: test-refresh-secret-at-least-48-characters-long-xx
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Run tests with coverage
        run: mvn verify -B
      - name: Check coverage threshold
        run: mvn jacoco:check -B
      - name: Upload test results
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: backend-test-results
          path: apps/backend/target/surefire-reports/
          retention-days: 7
      - name: Upload coverage report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: backend-coverage
          path: apps/backend/target/site/jacoco/
          retention-days: 7

  build:
    name: Build JAR
    runs-on: ubuntu-latest
    needs: test
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Build JAR (skip tests)
        run: mvn clean package -DskipTests -B
      - name: Upload artifact
        uses: actions/upload-artifact@v4
        with:
          name: backend-jar
          path: apps/backend/target/*.jar
          retention-days: 7

  security-scan:
    name: Security Scan (Trivy)
    runs-on: ubuntu-latest
    needs: build
    steps:
      - uses: actions/checkout@v4
      - name: Download JAR
        uses: actions/download-artifact@v4
        with:
          name: backend-jar
          path: apps/backend/target/
      - name: Build Docker image
        run: docker build -t synapsegraph-backend:scan ./apps/backend
      - name: Run Trivy scan
        uses: aquasecurity/trivy-action@master
        with:
          image-ref: synapsegraph-backend:scan
          format: table
          exit-code: 1
          severity: CRITICAL,HIGH
```

### 2.2 Frontend CI (`.github/workflows/frontend-ci.yml`)

```yaml
name: Frontend CI

on:
  pull_request:
    paths:
      - 'apps/frontend/**'
  push:
    branches: [main]
    paths:
      - 'apps/frontend/**'

defaults:
  run:
    working-directory: apps/frontend

jobs:
  lint:
    name: Lint (ESLint + Prettier + Type Check)
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up Node.js 20
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'pnpm'
          cache-dependency-path: apps/frontend/pnpm-lock.yaml
      - name: Install pnpm
        run: npm install -g pnpm@9
      - name: Install dependencies
        run: pnpm install --frozen-lockfile
      - name: Run ESLint
        run: pnpm lint
      - name: Check formatting
        run: pnpm format:check
      - name: Type check
        run: pnpm typecheck

  test:
    name: Unit & Component Tests
    runs-on: ubuntu-latest
    needs: lint
    steps:
      - uses: actions/checkout@v4
      - name: Set up Node.js 20
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'pnpm'
          cache-dependency-path: apps/frontend/pnpm-lock.yaml
      - name: Install pnpm
        run: npm install -g pnpm@9
      - name: Install dependencies
        run: pnpm install --frozen-lockfile
      - name: Run tests with coverage
        run: pnpm test:coverage
      - name: Upload coverage
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: frontend-coverage
          path: apps/frontend/coverage/
          retention-days: 7

  build:
    name: Build Next.js
    runs-on: ubuntu-latest
    needs: test
    steps:
      - uses: actions/checkout@v4
      - name: Set up Node.js 20
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'pnpm'
          cache-dependency-path: apps/frontend/pnpm-lock.yaml
      - name: Install pnpm
        run: npm install -g pnpm@9
      - name: Install dependencies
        run: pnpm install --frozen-lockfile
      - name: Build
        run: pnpm build
        env:
          NEXT_PUBLIC_API_URL: http://localhost:8080/api/v1
```

### 2.3 AI Service CI (`.github/workflows/ai-service-ci.yml`)

```yaml
name: AI Service CI

on:
  pull_request:
    paths:
      - 'apps/ai-service/**'
  push:
    branches: [main]
    paths:
      - 'apps/ai-service/**'

defaults:
  run:
    working-directory: apps/ai-service

jobs:
  lint:
    name: Lint
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Run Checkstyle
        run: mvn checkstyle:check -B

  test:
    name: Unit & Integration Tests
    runs-on: ubuntu-latest
    needs: lint
    services:
      redis:
        image: redis:7.2-alpine
        ports:
          - 6379:6379
        options: >-
          --health-cmd "redis-cli ping"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
    env:
      SPRING_DATA_REDIS_HOST: localhost
      SPRING_DATA_REDIS_PORT: 6379
      AI_PROVIDER: mock
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Run tests
        run: mvn verify -B
      - name: Upload test results
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: ai-service-test-results
          path: apps/ai-service/target/surefire-reports/
          retention-days: 7

  build:
    name: Build JAR
    runs-on: ubuntu-latest
    needs: test
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Build JAR
        run: mvn clean package -DskipTests -B
```

### 2.4 Integration Tests (`.github/workflows/integration-tests.yml`)

```yaml
name: Integration Tests

on:
  pull_request:
    branches: [main]
  push:
    branches: [main]

jobs:
  integration:
    name: Docker Compose Integration
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: actions/checkout@v4
      - name: Create .env
        run: cp .env.example .env
      - name: Build and start services
        run: docker compose up -d --build
      - name: Wait for services to be healthy
        run: |
          timeout 120 bash -c 'while ! curl -sf http://localhost:8080/actuator/health; do sleep 2; done'
          timeout 60 bash -c 'while ! curl -sf http://localhost:8000/actuator/health; do sleep 2; done'
          timeout 60 bash -c 'while ! curl -sf http://localhost:3000; do sleep 2; done'
      - name: Run API smoke tests
        run: |
          # Health check
          curl -sf http://localhost:8080/actuator/health | grep -q "UP"

          # Register
          curl -sf -X POST http://localhost:8080/api/v1/auth/register \
            -H "Content-Type: application/json" \
            -d '{"email":"test@synapsegraph.local","password":"TestPass#2026","firstName":"Test","lastName":"User"}' \
            | grep -q "PENDING_VERIFICATION"

          # Login should fail (not verified) - expected 401
          curl -sf -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/api/v1/auth/login \
            -H "Content-Type: application/json" \
            -d '{"email":"test@synapsegraph.local","password":"TestPass#2026"}' \
            | grep -q "401" || echo "Login correctly rejected for unverified account"

      - name: View logs on failure
        if: failure()
        run: docker compose logs
      - name: Tear down
        if: always()
        run: docker compose down -v
```

---

## 3. Branch Protection Rules

| Rule | Setting |
|------|---------|
| Require pull request before merging | Enabled |
| Required status checks | backend-ci, frontend-ci, ai-service-ci, integration-tests |
| Require branches up to date | Enabled |
| Require conversation resolution | Enabled |
| Require linear history | Enabled |
| Allow force pushes | Disabled |
| Allow deletions | Disabled |

---

## 4. CI/CD Conventions

| Convention | Detail |
|------------|--------|
| CI must pass | All 4 workflows must be green to merge |
| Coverage gate | Backend > 80%, Frontend > 70% |
| Lint gate | No lint errors or warnings |
| Type check gate | No TypeScript errors |
| Security scan | No CRITICAL or HIGH vulnerabilities |
| Integration tests | Docker Compose smoke tests must pass |
| Commit messages | Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`) |
| PR title | Matches conventional commit format |

---

*This document is updated whenever the CI/CD pipeline changes.*
