# SynapseGraph — Open Source Contributor Guide

Welcome to SynapseGraph! This guide will help you understand the codebase, set up your development environment, and start contributing — whether you're fixing a bug, adding a feature, or building a plugin.

---

## Table of Contents

1. [Repository Structure](#1-repository-structure)
2. [Development Environment Setup](#2-development-environment-setup)
3. [Architecture Overview](#3-architecture-overview)
4. [Understanding the Codebase](#4-understanding-the-codebase)
5. [Extension Points — How to Build Plugins](#5-extension-points--how-to-build-plugins)
   - 5.1 [Add a New Scoring Dimension](#51-add-a-new-scoring-dimension)
   - 5.2 [Add a New LLM Provider](#52-add-a-new-llm-provider)
   - 5.3 [Swap the ML Model](#53-swap-the-ml-model)
   - 5.4 [Add a New Integration (Jira, GitHub, Slack, etc.)](#54-add-a-new-integration)
   - 5.5 [Add a New Notification Type](#55-add-a-new-notification-type)
   - 5.6 [Add a New Explanation Generator](#56-add-a-new-explanation-generator)
6. [Contributing Workflow](#6-contributing-workflow)
7. [Coding Standards](#7-coding-standards)
8. [Testing](#8-testing)
9. [Frontend Contributions](#9-frontend-contributions)

---

## 1. Repository Structure

```
SynapseGraph/
├── apps/
│   ├── frontend/              # Next.js 14 + TypeScript (port 3002)
│   ├── backend/               # Spring Boot 3.3 + Java 21 (port 8081)
│   └── ai-service/            # AI scoring + LLM explanations (port 8000)
│
├── packages/
│   ├── ml-scoring/            # Python ML training pipeline
│   │   └── training/
│   │       ├── features.py    # 18-feature extraction
│   │       └── train.py       # XGBoost training + ONNX export
│   ├── api-contracts/         # OpenAPI specs
│   └── shared-types/          # Shared TypeScript types
│
├── database/
│   ├── seed/                  # Seed SQL (roles, skills, interests)
│   └── schema/                # Schema diagrams
│
├── docs/
│   ├── prd/                   # Product requirements
│   ├── architecture/          # System architecture, coding standards
│   ├── ai/                    # AI architecture, recommendation guide
│   ├── api/                   # API design docs
│   ├── database/              # Database design
│   ├── decisions/             # Architecture Decision Records (ADRs)
│   └── roadmap/               # Task backlog, implementation plan
│
├── infrastructure/
│   ├── docker/                # Dockerfiles per service
│   ├── kubernetes/            # K8s manifests
│   └── monitoring/            # Prometheus, Grafana configs
│
├── docker-compose.yml         # Full stack orchestration
├── .env.example                # Environment variables template
├── CONTRIBUTING.md            # Contribution guidelines
├── LICENSE                    # MIT License
└── README.md                  # Project overview
```

### Where to look for what

| I want to... | Look in |
|-------------|---------|
| Fix a UI bug | `apps/frontend/src/` |
| Add an API endpoint | `apps/backend/src/main/java/com/synapsegraph/` |
| Change AI scoring logic | `apps/ai-service/src/main/java/com/synapsegraph/ai/scoring/` |
| Add a new LLM provider | `apps/ai-service/src/main/java/com/synapsegraph/ai/client/` |
| Retrain the ML model | `packages/ml-scoring/training/` |
| Add a database migration | `apps/backend/src/main/resources/db/migration/` |
| Change auth/security | `apps/backend/src/main/java/com/synapsegraph/config/SecurityConfig.java` |
| Add a notification type | `apps/backend/src/main/java/com/synapsegraph/notification/domain/NotificationType.java` |
| Add an external integration | `apps/backend/src/main/java/com/synapsegraph/integration/` |

---

## 2. Development Environment Setup

### Prerequisites

| Tool | Version | Required for |
|------|---------|-------------|
| Docker | 24+ | Running PostgreSQL, Redis, MailHog |
| Node.js | 20+ | Frontend |
| Java | 21 | Backend + AI Service |
| Python | 3.10+ | ML training (optional) |
| Maven | 3.9+ | Backend + AI Service builds |
| pnpm | 9+ | Frontend package manager |

### Step 1: Start Infrastructure

```bash
git clone https://github.com/yourusername/SynapseGraph.git
cd SynapseGraph

# Start PostgreSQL, Redis, MailHog
docker compose up -d postgres redis mailhog
```

### Step 2: Start Backend

```bash
cd apps/backend

# Set environment variables
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/synapsegraph
export SPRING_DATASOURCE_USERNAME=synapsegraph
export SPRING_DATASOURCE_PASSWORD=synapsegraph_dev
export SPRING_DATA_REDIS_HOST=localhost
export SPRING_DATA_REDIS_PORT=6381
export JWT_ACCESS_SECRET=your-access-secret-min-48-chars-please-xxxxx-xxxxx
export JWT_REFRESH_SECRET=your-refresh-secret-min-48-chars-please-xxxx-xxxxx

# Run
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--server.port=8081
```

### Step 3: Start Frontend

```bash
cd apps/frontend
pnpm install
pnpm dev
```

Frontend runs on http://localhost:3002 with API proxying to backend on 8081.

### Step 4: Start AI Service (optional)

```bash
cd apps/ai-service
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

If the AI service is not running, the backend automatically falls back to local scoring. You don't need it for most development.

### Step 5: Start Ollama for LLM (optional)

```bash
docker compose up -d ollama
# Pull the model
docker exec sg-ollama ollama pull qwen2.5:14b
```

Set `AI_PROVIDER=ollama` in the AI service environment. If Ollama isn't running, the AI service uses `mock` provider with template explanations.

### Test Accounts

| Role | Email | Password |
|------|-------|----------|
| Manager | `manager@test.com` | `TestPass123!` |
| Developer | `dev@test.com` — `dev5@test.com` | `TestPass123!` |

---

## 3. Architecture Overview

```
┌──────────────┐     ┌──────────────┐     ┌──────────────────────┐
│  Frontend     │     │  Backend     │     │  AI Service           │
│  (Next.js)    │     │  (Spring     │     │  (Spring Boot)        │
│               │     │  Boot)       │     │                      │
│  Dashboard    │────▶│  Auth/JWT    │────▶│  ┌────────────────┐  │
│  Profiles     │     │  Profiles    │     │  │ Scoring Engine  │  │
│  Tasks        │◀────│  Tasks       │◀────│  │ (6 dimensions   │  │
│  Recs         │     │  Matching    │     │  │  + GBDT ML)     │  │
│  Analytics    │     │  Notifications│    │  └────────────────┘  │
│  Settings     │     │  Analytics   │     │  ┌────────────────┐  │
│               │     │  Integrations│     │  │ LLM Explainer   │  │
└──────────────┘     └──────────────┘     │  │ (Ollama/OpenAI) │  │
                      │              │     │  └────────────────┘  │
                 ┌────┴────┐         │     └──────────────────────┘
                 │PostgreSQL│        │
                 │Redis    │────────┘
                 └─────────┘
```

### Bounded Contexts (Backend)

The backend follows Domain-Driven Design with 6 bounded contexts:

| Context | Package | Responsibility |
|---------|---------|----------------|
| Identity | `com.synapsegraph.identity` | Users, roles, JWT auth, OAuth2, rate limiting |
| Profile | `com.synapsegraph.profile` | Developer profiles, skills, interests, projects, career goals, bandwidth |
| Matching | `com.synapsegraph.matching` | Tasks, requirements, recommendations, assignments, feedback |
| Notification | `com.synapsegraph.notification` | In-app notifications, email, preferences, DND windows |
| Analytics | `com.synapsegraph.analytics` | Team analytics, org analytics, developer self-analytics, recommendation effectiveness |
| Integration | `com.synapsegraph.integration` | GitHub, Jira, Slack third-party integrations |

Each context has the same internal structure:
```
com.synapsegraph.<context>/
├── controller/     # REST endpoints
├── service/        # Business logic
├── domain/         # JPA entities
├── dto/            # Request/Response records
└── repository/     # Spring Data JPA interfaces
```

### Frontend Structure

```
apps/frontend/src/
├── app/                        # Next.js App Router pages
│   ├── (auth)/                 # Auth pages (login, register, callback)
│   └── (dashboard)/            # Dashboard pages (tasks, profile, analytics, etc.)
├── components/                 # React components
│   ├── ui/                     # shadcn/ui primitives (Button, Card, Input, etc.)
│   ├── layout/                 # Sidebar, Header
│   ├── auth/                   # ProtectedRoute
│   ├── dashboard/              # StatCard, charts, tables
│   ├── profile/                # SkillBadge, BandwidthBar, completeness widget
│   ├── notification/           # NotificationBell
│   └── integration/            # IntegrationCard
├── lib/
│   ├── api/                    # API client + per-domain API modules
│   ├── stores/                 # Zustand stores (auth)
│   ├── types/                  # TypeScript type definitions
│   └── utils/                  # Utilities (cn, formatters)
└── middleware.ts               # Next.js middleware (pass-through)
```

---

## 4. Understanding the Codebase

### Request Flow Example: "Create a Task"

```
1. Manager clicks "Create Task" in frontend
   → POST /api/v1/tasks (via Next.js proxy → backend:8081)

2. Backend: TaskController.createTask()
   → validates request
   → TaskService.createTask()
     → saves Task entity
     → saves TaskRequirement entities (skill requirements)
   → returns TaskResponse

3. Manager clicks "Generate Recommendations"
   → POST /api/v1/tasks/{id}/recommendations/regenerate

4. Backend: RecommendationController.regenerateRecommendations()
   → RecommendationService.regenerateRecommendations()
     → calls AI service (async, CompletableFuture)
     → if AI service unavailable → generateAndPersistLocalRecommendations()
     → persists Recommendation + DimensionScore entities
     → sends RECOMMENDATION_READY notification

5. Manager views recommendations
   → GET /api/v1/tasks/{id}/recommendations
   → returns ranked list with scores, explanations, concerns
```

### Key Design Decisions

| Decision | Why |
|---------|-----|
| **Monorepo** | Single repo for frontend, backend, AI service, and ML pipeline. Easy to cross-reference and keep in sync. |
| **Bounded contexts** | Each domain (identity, profile, matching, etc.) is self-contained with its own entities, services, and controllers. Prevents god classes. |
| **Records for DTOs** | Java records provide immutability, less boilerplate, and clear data contracts. |
| **Constructor injection only** | No `@Autowired` on fields. Easier testing, explicit dependencies. |
| **Flyway migrations** | Database schema is versioned and reproducible. No manual SQL. |
| **ONNX for ML** | Language-agnostic model format. Train in Python, infer in Java. No Python runtime needed in production. |
| **Strategy pattern for scoring + LLM** | Add new scorers or LLM providers without touching existing code. |
| **Next.js proxy rewrites** | Eliminates CORS issues. Browser calls same-origin, Next.js forwards to backend. |

---

## 5. Extension Points — How to Build Plugins

SynapseGraph is designed to be extensible. Here are the main plugin points:

### Extension Point Summary

| Plugin Point | Interface | Pattern | Selector |
|-------------|-----------|---------|----------|
| Scoring Dimension | `DimensionScorer` | Spring `List<Bean>` auto-discovery | Auto (component scan) |
| LLM Provider | `LlmClient` | Spring `List<Bean>` + `@ConditionalOnProperty` | `ai.provider` config |
| ML Model | `GBDTScoringEngine` | File-based (ONNX) | `ai.model.path` config |
| Explanation Generator | `ExplanationGenerator` | `@Primary` bean | Spring `@Primary` |
| Integration Provider | (no interface) | Per-provider service | Manual wiring |
| Notification Type | `NotificationType` enum | Enum + dispatch | Add enum value |

---

### 5.1 Add a New Scoring Dimension

Want to add a "team fit" or "learning agility" dimension? Here's how:

**Step 1:** Create a new scorer implementing `DimensionScorer`:

```java
// apps/ai-service/src/main/java/com/synapsegraph/ai/scoring/TeamFitScorer.java

package com.synapsegraph.ai.scoring;

import org.springframework.stereotype.Component;

@Component
public class TeamFitScorer implements DimensionScorer {

    @Override
    public String getDimensionName() {
        return "teamFit";
    }

    @Override
    public double score(ScoringContext context) {
        DeveloperProfileDto dev = context.developer();
        TaskDetailsDto task = context.task();

        // Your scoring logic here — return 0-100
        double score = calculateTeamFit(dev, task);
        return Math.max(0, Math.min(100, score));
    }

    private double calculateTeamFit(DeveloperProfileDto dev, TaskDetailsDto task) {
        // Example: developers who've worked with team members before score higher
        // Implement your logic here
        return 50.0; // neutral default
    }
}
```

**Step 2:** Register the weight in `ScoringEngine`:

```java
// In ScoringEngine.java, add to DEFAULT_WEIGHTS:
private static final Map<String, Double> DEFAULT_WEIGHTS = Map.of(
    DIM_SKILL_MATCH, 0.35,        // reduced from 0.40
    DIM_EXPERIENCE, 0.18,         // reduced from 0.20
    DIM_INTEREST, 0.12,           // reduced from 0.15
    DIM_BANDWIDTH, 0.08,          // reduced from 0.10
    DIM_CAREER_GOAL, 0.07,        // reduced from 0.10
    DIM_HISTORICAL, 0.05,         // unchanged
    "teamFit", 0.15               // new dimension
);
```

**Step 3:** Add the feature to the ML pipeline (if using GBDT):

```python
# In packages/ml-scoring/training/features.py
# Add new feature to FEATURE_NAMES and extract_features()

FEATURE_NAMES = [
    ...existing 18 features...,
    "team_fit_score",   # new
]
```

Retrain the model:
```bash
python packages/ml-scoring/training/train.py --synthetic-only \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx
```

That's it. The `ScoringEngine` auto-discovers all `DimensionScorer` beans via Spring component scan. No registration needed.

---

### 5.2 Add a New LLM Provider

Want to use OpenAI GPT-4o or Anthropic Claude instead of Ollama?

**Step 1:** Create a new client implementing `LlmClient`:

```java
// apps/ai-service/src/main/java/com/synapsegraph/ai/client/OpenAILlmClient.java

package com.synapsegraph.ai.client;

import com.synapsegraph.ai.dto.LlmRequest;
import com.synapsegraph.ai.dto.LlmResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.concurrent.CompletableFuture;

@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "openai")
public class OpenAILlmClient implements LlmClient {

    private final RestClient restClient;

    public OpenAILlmClient(
            @Value("${ai.openai.api-key:${OPENAI_API_KEY:}}") String apiKey,
            @Value("${ai.openai.model:gpt-4o}") String model
    ) {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        // Build OpenAI chat completion request
        // Call API, parse response
        // Return LlmResponse
        throw new UnsupportedOperationException("Implement me");
    }

    @Override
    public CompletableFuture<LlmResponse> completeAsync(LlmRequest request) {
        return CompletableFuture.supplyAsync(() -> complete(request));
    }

    @Override
    public boolean isAvailable() {
        // Check if API key is configured
        return true;
    }

    @Override
    public String getProviderName() {
        return "openai";
    }
}
```

**Step 2:** Add configuration in `application.yml`:

```yaml
ai:
  provider: openai
  openai:
    api-key: ${OPENAI_API_KEY:}
    model: gpt-4o
```

**Step 3:** Set the environment variable and restart:

```bash
export AI_PROVIDER=openai
export OPENAI_API_KEY=sk-...
```

The `LlmClientFactory` automatically selects the right provider by matching `ai.provider` to `getProviderName()`. Falls back to `mock` if no provider matches.

**Existing providers:**

| Provider | Class | Config Value |
|----------|-------|-------------|
| Ollama (local) | `OllamaLlmClient` | `ai.provider=ollama` |
| Mock (template) | `MockLlmClient` | `ai.provider=mock` |

---

### 5.3 Swap the ML Model

Want to use a different model architecture (e.g., LightGBM, TensorFlow)?

**Option A: Retrain with different data (same XGBoost)**

```bash
# Train on real assignment data
python packages/ml-scoring/training/train.py \
  --db-url 'postgresql://synapsegraph:synapsegraph_dev@localhost:5433/synapsegraph' \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx

# Restart AI service to load new model
```

**Option B: Use a different model (any ONNX-compatible)**

1. Train your model in Python (LightGBM, TensorFlow, PyTorch)
2. Export to ONNX format
3. Place the `.onnx` file at the configured path
4. Ensure input features match the 18 expected by `GBDTScoringEngine.extractFeatures()`
5. If features differ, modify `extractFeatures()` and `FEATURE_NAMES` in `GBDTScoringEngine.java`

**Option C: Disable ML (use rule-based only)**

```bash
# Remove or rename the model file
mv apps/ai-service/src/main/resources/models/gbdt_scoring.onnx \
   apps/ai-service/src/main/resources/models/gbdt_scoring.onnx.bak
# Restart — rule-based scoring is used automatically
```

---

### 5.4 Add a New Integration

Want to add Linear, Asana, or Trello integration?

**Step 1:** Add the provider to the enum:

```java
// apps/backend/src/main/java/com/synapsegraph/integration/domain/IntegrationProvider.java

public enum IntegrationProvider {
    GITHUB, JIRA, SLACK,
    LINEAR  // new
}
```

**Step 2:** Create the integration service:

```java
// apps/backend/src/main/java/com/synapsegraph/integration/service/LinearIntegrationService.java

package com.synapsegraph.integration.service;

import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.dto.IntegrationResponse;
import com.synapsegraph.integration.repository.IntegrationRepository;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Service
@Transactional
public class LinearIntegrationService {

    private final IntegrationRepository integrationRepository;
    private final TaskRepository taskRepository;
    private final RestClient restClient;

    public LinearIntegrationService(IntegrationRepository integrationRepository,
                                     TaskRepository taskRepository) {
        this.integrationRepository = integrationRepository;
        this.taskRepository = taskRepository;
        this.restClient = RestClient.builder().build();
    }

    public IntegrationResponse connect(UUID userId, String apiKey, String teamKey) {
        // Store credentials, mark as connected
        // ...
        throw new UnsupportedOperationException("Implement me");
    }

    public void sync(UUID userId) {
        // Fetch issues from Linear API
        // Create Task entities with externalRef = "LINEAR-123"
        // ...
    }

    public void disconnect(UUID userId) {
        // Mark as disconnected
        // ...
    }
}
```

**Step 3:** Create the request DTO:

```java
// apps/backend/src/main/java/com/synapsegraph/integration/dto/LinearConnectRequest.java

package com.synapsegraph.integration.dto;

import jakarta.validation.constraints.NotBlank;

public record LinearConnectRequest(
    @NotBlank String apiKey,
    @NotBlank String teamKey
) {}
```

**Step 4:** Add endpoints to `IntegrationController`:

```java
// In IntegrationController.java, add:

private final LinearIntegrationService linearService;

@PostMapping("/linear/connect")
@PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
public ApiResponse<IntegrationResponse> connectLinear(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody LinearConnectRequest request) {
    return ApiResponse.success(linearService.connect(principal.getId(), request.apiKey(), request.teamKey()));
}

@PostMapping("/linear/sync")
@PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
public ApiResponse<Void> syncLinear(@AuthenticationPrincipal UserPrincipal principal) {
    linearService.sync(principal.getId());
    return ApiResponse.success(null);
}

@DeleteMapping("/linear")
@PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
public ApiResponse<Void> disconnectLinear(@AuthenticationPrincipal UserPrincipal principal) {
    linearService.disconnect(principal.getId());
    return ApiResponse.success(null);
}
```

**Step 5:** Add the frontend card in the integrations page and the API function in `integration.ts`.

---

### 5.5 Add a New Notification Type

**Step 1:** Add to the enum:

```java
// apps/backend/src/main/java/com/synapsegraph/notification/domain/NotificationType.java

public enum NotificationType {
    ASSIGNMENT_REQUEST,
    ASSIGNMENT_ACCEPTED,
    ASSIGNMENT_DECLINED,
    ASSIGNMENT_COMPLETED,
    ASSIGNMENT_CANCELLED,
    RECOMMENDATION_READY,
    TASK_STATUS_CHANGED,
    PROFILE_UPDATE_SUGGESTION,
    ROLE_CHANGED,
    SKILL_GAP_DETECTED  // new
}
```

**Step 2:** Trigger it from your service:

```java
notificationService.createNotification(
    userId,
    NotificationType.SKILL_GAP_DETECTED,
    "Skill gap detected",
    "Your team is missing Kubernetes skills for 3 open tasks",
    null  // optional metadata (JSON string)
);
```

**Step 3:** Add the icon in the frontend `NotificationBell`:

```typescript
// In NotificationBell.tsx, add to typeIconMap:
const typeIconMap: Record<string, LucideIcon> = {
    // ...existing...
    SKILL_GAP_DETECTED: AlertTriangle,
}
```

---

### 5.6 Add a New Explanation Generator

Want to use a different approach for explanations (e.g., rule-based with rich templates)?

**Step 1:** Implement `ExplanationGenerator`:

```java
// apps/ai-service/src/main/java/com/synapsegraph/ai/explanation/RuleExplanationGenerator.java

package com.synapsegraph.ai.explanation;

import org.springframework.stereotype.Service;

@Service
public class RuleExplanationGenerator implements ExplanationGenerator {

    @Override
    public ExplanationResult generate(ExplanationContext context) {
        // Build explanation from dimension scores using rich templates
        String explanation = buildRichExplanation(context);
        String concerns = buildConcerns(context);
        return new ExplanationResult(explanation, concerns);
    }

    private String buildRichExplanation(ExplanationContext ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append(ctx.developerName()).append(" ");

        if (ctx.skillMatchScore() > 80) {
            sb.append("has exceptional skill alignment");
        } else if (ctx.skillMatchScore() > 60) {
            sb.append("has good skill coverage");
        } else {
            sb.append("has partial skill coverage");
        }

        // Add more template logic...
        return sb.toString();
    }
}
```

**Step 2:** To make it the primary generator, add `@Primary`:

```java
@Service
@Primary  // This takes priority over LlmExplanationGenerator
public class RuleExplanationGenerator implements ExplanationGenerator {
    ...
}
```

Or keep it as a secondary and inject by name where needed.

---

## 6. Contributing Workflow

### Before You Start

1. Check existing issues and PRs to avoid duplicates
2. For new features, open an issue first to discuss the approach
3. For bug fixes, feel free to submit a PR directly

### Pull Request Process

```bash
# 1. Fork and clone
git clone https://github.com/yourusername/SynapseGraph.git
cd SynapseGraph

# 2. Create a feature branch
git checkout -b feat/add-linear-integration

# 3. Make your changes
# ...code...

# 4. Run tests
cd apps/backend && mvn test
cd apps/ai-service && mvn test
cd apps/frontend && pnpm build

# 5. Commit with conventional commits
git commit -m "feat(integration): add Linear task sync support"

# 6. Push and create PR
git push origin feat/add-linear-integration
```

### Commit Message Convention

```
<type>(<scope>): <description>

Types: feat, fix, docs, refactor, test, chore, ci
Scopes: auth, profile, matching, notification, analytics, integration, ai, frontend, backend
```

Examples:
```
feat(ai): add OpenAI LLM provider
fix(auth): handle expired refresh tokens correctly
docs(readme): update quick start instructions
test(matching): add AssignmentService edge case tests
```

---

## 7. Coding Standards

### Java (Backend + AI Service)

| Rule | Example |
|------|---------|
| Records for DTOs | `public record TaskResponse(UUID id, String title, ...)` |
| Constructor injection only | `public TaskService(TaskRepository repo) { this.repo = repo; }` |
| No `@Autowired` on fields | Use constructor injection |
| SLF4J for logging | `private static final Logger log = LoggerFactory.getLogger(MyClass.class);` |
| Lombok for entities | `@Getter @Setter @Builder @NoArgsConstructor(access = PROTECTED)` |
| Package by feature/context | `com.synapsegraph.matching.service.TaskService` |
| Flyway for schema changes | `V17__add_linear_ref_to_tasks.sql` |
| `@PreAuthorize` on endpoints | `@PreAuthorize("hasRole('MANAGER')")` |

### TypeScript (Frontend)

| Rule | Example |
|------|---------|
| Strict mode (no `any`) | `interface Profile { userId: string; ... }` |
| Functional components | `export default function TaskPage() { ... }` |
| Zustand for state | `useAuthStore((state) => state.user)` |
| SWR for data fetching | `useSWR('/tasks', () => taskApi.getTasks())` |
| RHF + Zod for forms | `const schema = z.object({ email: z.string().email() })` |
| shadcn/ui components | `<Button variant="outline">Click</Button>` |
| No default exports for utils | `export function cn(...) { ... }` |

### Python (ML Pipeline)

| Rule | Example |
|------|---------|
| Type hints | `def extract_features(dev: dict, task: dict) -> np.ndarray:` |
| NumPy for arrays | `return np.array([...], dtype=np.float32)` |
| Feature names documented | `FEATURE_NAMES = ["skill_match_score", ...]` |

---

## 8. Testing

### Backend Tests

```bash
cd apps/backend
mvn test                    # Run all 40 tests
mvn test -Dtest=AuthServiceTest  # Run specific test class
```

Tests use:
- JUnit 5
- Mockito (mock repositories/services)
- `@MockitoSettings(strictness = LENIENT)` to avoid unnecessary stubbing errors
- H2 in-memory database (PostgreSQL mode) for integration tests

### AI Service Tests

```bash
cd apps/ai-service
mvn test  # 18 tests
```

Tests cover:
- `SkillMatchScorer` — proficiency matching, bonuses, partial credit
- `BandwidthAvailabilityScorer` — availability windows, thresholds
- Context load test

### Frontend

```bash
cd apps/frontend
pnpm build  # Type check + build (catches most errors)
pnpm lint   # ESLint
```

### ML Model

```bash
cd packages/ml-scoring/training
python train.py --synthetic-only --output /tmp/test_model.onnx
# Verify model loads and produces predictions
```

### Writing New Tests

**Backend service test example:**

```java
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MyServiceTest {

    @Mock MyRepository repository;
    @InjectMocks MyService service;

    @Test
    void shouldDoSomething() {
        when(repository.findById(any())).thenReturn(Optional.of(entity));
        var result = service.doSomething();
        assertThat(result).isNotNull();
    }
}
```

---

## 9. Frontend Contributions

### Adding a New Page

1. Create the page in `apps/frontend/src/app/(dashboard)/my-feature/page.tsx`:

```tsx
'use client'

import useSWR from 'swr'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { apiClient } from '@/lib/api/client'

export default function MyFeaturePage() {
  const { data, error } = useSWR('/my-feature', () =>
    apiClient.get<MyDataType[]>('/my-feature')
  )

  if (error) return <p>Failed to load</p>
  if (!data?.data) return <p>Loading...</p>

  return (
    <Card>
      <CardHeader>
        <CardTitle>My Feature</CardTitle>
      </CardHeader>
      <CardContent>
        {/* content */}
      </CardContent>
    </Card>
  )
}
```

2. Add the API function in `apps/frontend/src/lib/api/myFeature.ts`:

```typescript
import { apiClient } from '@/lib/api/client'

export interface MyDataType {
  id: string
  name: string
}

export const myFeatureApi = {
  getAll: () => apiClient.get<MyDataType[]>('/my-feature'),
}
```

3. Add the route to the Sidebar in `apps/frontend/src/components/layout/Sidebar.tsx`

### Adding a New API Endpoint (Backend)

1. Create the DTO:

```java
public record MyRequest(@NotBlank String name) {}
public record MyResponse(UUID id, String name) {}
```

2. Add the endpoint:

```java
@RestController
@RequestMapping("/api/v1/my-feature")
public class MyController {

    private final MyService service;

    public MyController(MyService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ApiResponse<MyResponse> create(@Valid @RequestBody MyRequest request) {
        return ApiResponse.success(service.create(request));
    }
}
```

3. Add to `PUBLIC_PATHS` in `SecurityConfig` if the endpoint doesn't require auth.

4. Add a Flyway migration if you need new tables.

---

## Getting Help

- **Issues:** https://github.com/yourusername/SynapseGraph/issues
- **Discussions:** https://github.com/yourusername/SynapseGraph/discussions
- **Architecture docs:** `docs/architecture/system-architecture.md`
- **AI docs:** `docs/ai/ai-recommendation-guide.md`
- **ADRs:** `docs/decisions/`

## License

By contributing, you agree that your contributions will be licensed under the MIT License.
