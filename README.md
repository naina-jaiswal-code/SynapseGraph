# SynapseGraph

<table>
  <tr>
    <td align="center">
      <a href="docs/demo/Home.jpg">
        <img src="docs/demo/Home.jpg" alt="Home" width="250">
      </a>
    </td>
    <td align="center">
      <a href="docs/demo/Task%20AI%20recommendation.jpg">
        <img src="docs/demo/Task%20AI%20recommendation.jpg" alt="Task AI recommendation" width="250">
      </a>
    </td>
    <td align="center">
      <a href="docs/demo/AI%20recomendation.jpg">
        <img src="docs/demo/AI%20recomendation.jpg" alt="AI recommendation" width="250">
      </a>
    </td>
  </tr>
</table>

## AI-Powered Engineering Talent Intelligence Platform

**Match the right developer to the right task — every time.**

SynapseGraph uses Machine Learning and Large Language Models to intelligently match developers to engineering tasks based on skills, experience, bandwidth, career goals, and historical performance. Managers get ranked, explained recommendations in seconds. Developers get assignments aligned with their growth trajectory.

---

## Why SynapseGraph?

| Without SynapseGraph | With SynapseGraph |
|---------------------|-------------------|
| Manager scrolls team directory, picks based on gut feel | AI-ranked list of best-fit developers with scores and explanations |
| No systematic evaluation of skills or bandwidth | 6-dimension scoring: skills, experience, interests, bandwidth, career goals, past performance |
| Assignments feel random to developers | Every recommendation comes with a plain-English explanation of WHY |
| No learning from past assignment outcomes | GBDT model retrains on real accept/reject feedback |
| Skill gaps hidden until a project fails | Skill gap analytics surface missing capabilities early |
| 30+ minutes deliberating each assignment | Decision in 5 minutes with data backing |

---

## Architecture

### System Overview

```mermaid
graph TB
    subgraph Frontend["Frontend — Next.js 14"]
        FE[Dashboard, Profiles, Tasks,<br/>Recommendations, Analytics, Integrations]
    end

    subgraph Backend["Backend — Spring Boot 3.3"]
        AUTH[Auth & JWT]
        TASKS[Task Management]
        PROFILES[Profile Service]
        MATCH[Matching & Assignment]
        NOTIF[Notification Service]
        ANALYTICS[Analytics]
        INTEG[Integrations<br/>Slack, GitHub, Jira]
    end

    subgraph AIService["AI Service — Spring Boot 3.3"]
        PIPELINE[Recommendation Pipeline]
        GBDT[GBDT Scoring Engine<br/>XGBoost via ONNX]
        SCORERS[6 Dimension Scorers]
        LLM[LLM Explanation Generator]
        CLIENTS[LlmClientFactory]
        OLLAMA[Ollama Client<br/>Local, Free]
        OPENAI[OpenAI Client<br/>GPT-4o]
        ANTHROPIC[Anthropic Client<br/>Claude Sonnet]
        MOCK[Mock Client<br/>Fallback]
    end

    subgraph Data["Data Layer"]
        PG[(PostgreSQL 16)]
        RD[(Redis 7.2)]
    end

    FE -->|/api/v1/*| Backend
    Backend -->|HTTP| PIPELINE
    PIPELINE --> GBDT
    PIPELINE --> SCORERS
    PIPELINE --> LLM
    LLM --> CLIENTS
    CLIENTS --> OLLAMA
    CLIENTS --> OPENAI
    CLIENTS --> ANTHROPIC
    CLIENTS --> MOCK
    Backend --> PG
    Backend --> RD
    AIService --> PG

    style Frontend fill:#e1f5fe,stroke:#0288d1
    style Backend fill:#e8f5e9,stroke:#388e3c
    style AIService fill:#fff3e0,stroke:#f57c00
    style Data fill:#f3e5f5,stroke:#7b1fa2
```

### Three Services

| Service | Port | Tech | Role |
|---------|------|------|------|
| **Frontend** | 3002 | Next.js 14, React 18, TypeScript, Tailwind, shadcn/ui | User interface for managers and developers |
| **Backend** | 8081 | Spring Boot 3.3, Java 21, JPA/Hibernate, Flyway | Core API, auth, task management, notifications, analytics |
| **AI Service** | 8000 | Spring Boot 3.3, ONNX Runtime, Resilience4j | ML scoring + LLM explanations |

### Data Layer

| Store | Tech | Purpose |
|-------|------|---------|
| PostgreSQL 16 | Primary database | Users, profiles, tasks, recommendations, assignments, notifications |
| Redis 7.2 | Cache + rate limiting | Rate limiting, session data, caching |

---

## AI/ML Pipeline — How Recommendations Work

### End-to-End Flow

```mermaid
flowchart TD
    A["Manager creates task with<br/>required skills & complexity"] --> B["Backend triggers<br/>recommendation generation (async)"]
    B --> C["AI Service fetches<br/>all developer profiles from backend"]
    C --> D{"For each developer"}

    D --> E["ML scores 18 features<br/>via XGBoost GBDT (ONNX)"]
    D --> F["6 dimension scores computed<br/>skill, experience, interest,<br/>bandwidth, career, historical"]
    E --> G["Composite score =<br/>ML probability (0-100)"]
    F --> G
    G --> H["Confidence level determined<br/>HIGH / MEDIUM / LOW"]
    H --> I["LLM generates explanation<br/>in plain English"]
    I --> J["Ranked list returned to backend,<br/>persisted, manager notified"]
    J --> K["Manager reviews:<br/>shortlist / accept / reject / override"]
    K --> L["Feedback stored in DB"]
    L --> M["Retrain GBDT model<br/>learns from real outcomes"]
    M --> |"next iteration"| A

    style A fill:#e3f2fd,stroke:#1565c0
    style E fill:#fff3e0,stroke:#ef6c00
    style I fill:#f3e5f5,stroke:#6a1b9a
    style L fill:#e8f5e9,stroke:#2e7d32
    style M fill:#fce4ec,stroke:#c62828
```

### The Six Scoring Dimensions

```mermaid
pie title Scoring Weights
    "Skill Match (40%)" : 40
    "Experience Relevance (20%)" : 20
    "Interest Alignment (15%)" : 15
    "Bandwidth Availability (10%)" : 10
    "Career Goal Alignment (10%)" : 10
    "Historical Performance (5%)" : 5
```

| Dimension | Weight | What It Measures |
|-----------|--------|-----------------|
| **Skill Match** | 40% | Developer's proficiency vs task requirements. Bonuses for exceeding minimum, partial credit for below-minimum. |
| **Experience Relevance** | 20% | Domain similarity + tech stack overlap from past projects. |
| **Interest Alignment** | 15% | How task domain matches developer's stated interests. |
| **Bandwidth Availability** | 10% | Current workload with penalties for low availability and unavailability windows. |
| **Career Goal Alignment** | 10% | Whether the task helps the developer's stated career direction. |
| **Historical Performance** | 5% | Past assignment ratings and completion rate. |

### ML Scoring (XGBoost GBDT)

The ML model replaces a fixed linear formula with a learned model that captures **non-linear interactions**:

| Pattern | Rule-Based | ML (Learned) |
|---------|-----------|--------------|
| High skill match + high experience | Linear sum | **Synergy bonus** (+5) |
| 3+ missing skills | No extra penalty | **Extra penalty** (−8) |
| Bandwidth < 30% | Linear penalty | **Heavy penalty** (−10) |
| 5-star rating + many assignments | Linear sum | **Reliability bonus** (+5) |

**18 input features:**
- 6 dimension scores (skill match, experience, interest, bandwidth, career goal, historical)
- Profile completeness (%)
- Number of required skills, number of developer skills
- Task complexity (LOW/MEDIUM/HIGH)
- Developer assignment count, average rating
- Skill gap count (required skills developer doesn't have)
- Has bandwidth, has career goals, has projects, has historical data (binary)
- Skill coverage ratio (matched/required)

**Model performance:** 87.6% accuracy, 0.93 AUC-ROC

**Training data sources:**
- **Synthetic** (5000 samples) — bootstraps the model with no DB data needed
- **Real** — loads historical assignment outcomes from PostgreSQL (label = 1 if completed with rating >= 3, label = 0 if declined/cancelled/low rating)

**Inference:** ONNX Runtime in Java — the trained model is exported as `.onnx` and loaded at AI service startup. All candidates are scored in a single batch inference call.

**Retraining:** When managers accept/reject/override recommendations, the feedback is stored. Running `train.py` with `--db-url` retrains the model on real outcomes, making it smarter over time.

> **Deep dive:** See [AI Recommendation Guide](docs/ai/ai-recommendation-guide.md) for the full architecture, scoring formulas, training pipeline, and LLM prompt engineering details.

---

## LLM Provider Architecture

SynapseGraph supports **four pluggable LLM providers** — switch between them with a single environment variable. The `LlmClientFactory` selects the configured provider at runtime and auto-falls back to Mock if the provider is unavailable.

```mermaid
flowchart LR
    REQ["Explanation Request<br/>(task + developer profile + scores)"] --> FACTORY

    subgraph FACTORY["LlmClientFactory"]
        SELECT{"ai.provider = ?"}
    end

    SELECT -->|"ollama"| OLLAMA["OllamaLlmClient<br/>POST /api/generate<br/>Local, Free, Offline<br/>qwen2.5:14b"]
    SELECT -->|"openai"| OPENAI["OpenAiLlmClient<br/>POST /v1/chat/completions<br/>GPT-4o, GPT-4o-mini<br/>Bearer auth"]
    SELECT -->|"anthropic"| ANTHROPIC["AnthropicLlmClient<br/>POST /v1/messages<br/>Claude Sonnet, Opus<br/>x-api-key auth"]
    SELECT -->|"mock"| MOCK["MockLlmClient<br/>Static response<br/>Development only"]

    OLLAMA -->|"unavailable"| FALLBACK["MockLlmClient<br/>(inline fallback)"]
    OPENAI -->|"no API key / unavailable"| FALLBACK
    ANTHROPIC -->|"no API key / unavailable"| FALLBACK

    FALLBACK --> RESP["Explanation Result"]
    OLLAMA --> RESP
    OPENAI --> RESP
    ANTHROPIC --> RESP
    MOCK --> RESP

    RESP --> CB["Circuit Breaker<br/>(50% failure threshold)"]
    CB --> RETRY["Retry<br/>(3 attempts, exp backoff)"]
    RETRY --> OUT["Final LLM Response<br/>{explanation, potentialConcerns}"]

    style OLLAMA fill:#e8f5e9,stroke:#2e7d32
    style OPENAI fill:#e3f2fd,stroke:#1565c0
    style ANTHROPIC fill:#f3e5f5,stroke:#6a1b9a
    style MOCK fill:#fff9c4,stroke:#f57f17
    style FALLBACK fill:#ffebee,stroke:#c62828
```

### Provider Comparison

| Provider | `ai.provider` | API | Auth | Default Model | Cost | Best For |
|----------|---------------|-----|------|---------------|------|----------|
| **Ollama** | `ollama` | `/api/generate` | None | `qwen2.5:14b` | Free | Local dev, offline, air-gapped, no API costs |
| **OpenAI** | `openai` | `/v1/chat/completions` | `Bearer` token | `gpt-4o` | Pay per token | Production — best quality, low latency |
| **Anthropic** | `anthropic` | `/v1/messages` | `x-api-key` | `claude-sonnet-4-20250514` | Pay per token | Production — strong reasoning, long context |
| **Mock** | `mock` | N/A | N/A | N/A | Free | Development, CI/CD, testing |

### Configuration

All providers are configured via environment variables:

```bash
# --- Ollama (local, free) ---
AI_PROVIDER=ollama
OLLAMA_BASE_URL=http://ollama:11434
OLLAMA_MODEL=qwen2.5:14b

# --- OpenAI (cloud, production) ---
AI_PROVIDER=openai
OPENAI_API_KEY=sk-your-key-here
OPENAI_MODEL=gpt-4o          # or gpt-4o-mini, gpt-4-turbo
OPENAI_BASE_URL=https://api.openai.com   # optional, for proxies

# --- Anthropic (cloud, production) ---
AI_PROVIDER=anthropic
ANTHROPIC_API_KEY=sk-ant-your-key-here
ANTHROPIC_MODEL=claude-sonnet-4-20250514  # or claude-opus-4-20250514
ANTHROPIC_BASE_URL=https://api.anthropic.com

# --- Mock (development, no API needed) ---
AI_PROVIDER=mock
```

### How It Works

1. **`LlmClientFactory`** injects all active `LlmClient` beans and the `ai.provider` config value
2. At runtime, it filters by `getProviderName()` matching the configured provider
3. It calls `isAvailable()` — checks API key presence (OpenAI/Anthropic) or HTTP health probe (Ollama `/api/tags`)
4. If the configured provider is unavailable, it **auto-falls back** to `MockLlmClient`
5. All calls are wrapped with **Resilience4j circuit breaker** (50% failure threshold, 30s open-state wait) and **retry** (3 attempts, exponential backoff)

### LLM Request / Response

**Input (`LlmRequest`):**
- `prompt` — user prompt with task + developer profile + scores
- `systemPrompt` — loaded from `classpath:prompts/explanation-system.txt`
- `maxTokens` — default 500
- `temperature` — default 0.3

**Output (`LlmResponse`):**
- `content` — raw LLM text output
- `provider` — which provider was used (`"ollama"`, `"openai"`, `"anthropic"`, `"mock"`)
- `tokensUsed` — total tokens consumed (from API usage field)
- `durationMs` — wall-clock time for the API call

**Parsed result (`ExplanationResult`):**
```json
{
  "explanation": "Dev User1 is an excellent match — their expert-level Java
  and Spring Boot skills directly satisfy the core requirements. Their payment
  gateway project demonstrates proven experience building similar APIs. With 80%
  bandwidth available, they can start immediately.",
  "potentialConcerns": "No Redis experience at advanced level; may need
  ramp-up time for caching layer."
}
```

**Fallback:** If the LLM is unavailable, a template-based explanation is generated from the dimension scores. Scoring is never blocked by LLM availability.

> **Deep dive:** See [AI Recommendation Guide — LLM Section](docs/ai/ai-recommendation-guide.md#llm-explanations) for prompt engineering, response parsing, and provider implementation details.

---

### Confidence Levels

| Level | Criteria | Meaning |
|-------|----------|---------|
| **HIGH** | Profile > 70% complete AND skill match > 70 AND has assignment history | High data quality, confident recommendation |
| **MEDIUM** | Profile > 40% OR skill match > 50 | Moderate — some data missing |
| **LOW** | Neither | Low confidence — profile may be incomplete |

### Feedback Loop

```mermaid
flowchart LR
    GEN["Generate<br/>Recommendations"] --> MGR["Manager<br/>Reviews"]
    MGR -->|"accept"| ACC["Assignment<br/>Created"]
    MGR -->|"reject / override"| REJ["Feedback with<br/>reason stored"]
    ACC --> FB["Feedback stored<br/>in DB"]
    REJ --> FB
    FB --> RETRAIN["Retrain GBDT Model<br/>e.g. learns 'AWS exp matters more'"]
    RETRAIN --> |"next iteration"| GEN

    style GEN fill:#e3f2fd,stroke:#1565c0
    style RETRAIN fill:#fce4ec,stroke:#c62828
    style FB fill:#e8f5e9,stroke:#2e7d32
```

**Tracked metrics:**
- Top-1 acceptance rate (how often #1 pick was accepted)
- Top-3 acceptance rate
- Override rate (how often manager chose someone else)

---

## Integrations

```mermaid
flowchart LR
    subgraph SynapseGraph["SynapseGraph Backend"]
        TS["Task Service"]
        AS["Assignment Service"]
        NS["Notification Service"]
        IS["Integration Service"]
        WC["Webhook Controller"]
    end

    subgraph External["External Services"]
        SLACK["Slack<br/>Rich Block Kit messages<br/>Accept/Decline buttons"]
        GITHUB["GitHub<br/>Auto-create issues<br/>Auto-assign on accept<br/>Skill import from repos"]
        JIRA["Jira<br/>Import issues as tasks<br/>Basic auth (Cloud)"]
    end

    TS -->|"create issue"| IS
    IS -->|"dummy mode"| GITHUB
    AS -->|"assign issue"| IS
    AS -->|"notify"| NS
    NS -->|"send message"| IS
    IS -->|"dummy mode"| SLACK
    IS -->|"dummy mode"| JIRA

    SLACK -->|"interactive webhook<br/>(Accept/Decline)"| WC
    GITHUB -->|"PR webhook<br/>(progress tracking)"| WC
    WC --> AS

    style SynapseGraph fill:#e8f5e9,stroke:#388e3c
    style External fill:#fff3e0,stroke:#f57c00
```

### Dummy Data Mode

All integrations support a **dummy mode** for local development and testing — no real API calls are made:

| Integration | Dummy Trigger | Behavior |
|-------------|---------------|----------|
| **Slack** | Webhook URL contains `DUMMY` or `dummy` | Logs message instead of sending to Slack |
| **GitHub** | OAuth code is `dummy` or token is `dummy-github-token` | Returns 5 fake repos, creates fake issue refs, skips real API calls |
| **Jira** | Server URL contains `dummy` or `localhost` | Generates 10 fake issues (DUMMY-1 through DUMMY-10) |

This means you can test the **full integration flow** — task creation with GitHub issues, Slack notifications with Accept/Decline buttons, GitHub auto-assign on accept, PR webhook progress tracking — without any external accounts or API keys.

---

## Features

### For Managers

- **Task Management** — Create tasks with required skills, complexity, and timeline. Import tasks from Jira.
- **AI Recommendations** — Get ranked developer recommendations with composite scores, dimension breakdowns, confidence levels, and LLM-generated explanations.
- **Assignment Workflow** — Assign developers, track acceptance/decline, mark completion with outcome summary and performance rating.
- **Team Analytics** — Team overview, workload distribution, skill distribution, recommendation effectiveness metrics.
- **Org Analytics** — Organization-wide stats, skill gap analysis, profile completeness tracking.
- **Notifications** — Real-time notification bell for assignment status changes, recommendation readiness, and task updates.
- **Jira Integration** — Connect Jira and sync issues as tasks automatically. Dummy data mode for testing.

### For Developers

- **Profile Management** — Bio, skills with proficiency levels, projects, career goals, bandwidth, availability windows.
- **Profile Completeness** — Visual widget showing profile completeness percentage and missing fields.
- **Assignment Dashboard** — View pending, active, and completed assignments. Accept or decline with reasons.
- **Personal Analytics** — Profile completeness, total/active/completed assignments, recommendation match rate.
- **Notifications** — Get notified when assigned to tasks or when assignment status changes.
- **Google OAuth2 Login** — Sign in with Google or traditional email/password.

### Platform

- **Role-Based Access Control** — DEVELOPER, MANAGER, ADMIN roles with method-level security.
- **JWT Authentication** — Stateless auth with access/refresh tokens, token revocation, rate limiting.
- **Notification System** — In-app notifications with per-type preferences, email support, and DND windows.
- **External Integrations** — GitHub (skill detection from repos, auto-create issues, auto-assign on accept), Jira (task import), Slack (rich notifications with interactive Accept/Decline buttons).
- **Multi-Provider LLM** — Ollama (local), OpenAI (GPT-4o), Anthropic (Claude), Mock (fallback) — switchable via single env var with circuit breaker + retry.
- **Audit Logging** — All entity changes tracked with created_by, updated_by, and version fields.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | Next.js 14, React 18, TypeScript (strict), Tailwind CSS, shadcn/ui, Zustand, SWR, React Hook Form, Zod |
| Backend | Spring Boot 3.3, Java 21, JPA/Hibernate, Flyway, Spring Security, JWT, OAuth2 |
| AI Service | Spring Boot 3.3, Java 21, ONNX Runtime, Resilience4j |
| LLM Providers | Ollama (Qwen2.5:14b local) / OpenAI (GPT-4o) / Anthropic (Claude Sonnet) / Mock — pluggable via `ai.provider` |
| ML Pipeline | Python 3.10+, XGBoost, scikit-learn, ONNX, onnxmltools |
| Database | PostgreSQL 16 |
| Cache | Redis 7.2 |
| Infra | Docker, Docker Compose, GitHub Actions, Kubernetes (Helm charts ready) |

---

## Monorepo Structure

```
SynapseGraph/
├── apps/
│   ├── frontend/              # Next.js 14 + TypeScript
│   ├── backend/               # Spring Boot (auth, tasks, profiles, analytics)
│   └── ai-service/            # AI scoring + LLM explanations
│       └── src/main/java/com/synapsegraph/ai/
│           ├── client/        # LLM clients (Ollama, OpenAI, Anthropic, Mock)
│           ├── config/        # RestClient beans for each provider
│           ├── scoring/       # GBDT engine + 6 dimension scorers
│           ├── explanation/   # LLM + template explanation generators
│           └── pipeline/      # Recommendation orchestration
├── packages/
│   ├── ml-scoring/            # Python ML training pipeline (XGBoost -> ONNX)
│   │   └── training/
│   │       ├── features.py    # 18-feature extraction
│   │       └── train.py       # Model training + ONNX export
│   ├── api-contracts/         # OpenAPI specs
│   └── shared-types/          # Shared TypeScript types
├── database/
│   ├── migrations/            # Flyway SQL migrations (V1-V16)
│   └── seed/                  # Seed data (roles, skills, settings)
├── docs/
│   ├── prd/                   # Product requirements
│   ├── architecture/          # System architecture, coding standards
│   ├── ai/                    # AI agent architecture, recommendation guide
│   ├── api/                   # API design
│   ├── database/              # Database design
│   ├── decisions/             # Architecture Decision Records (ADRs)
│   └── roadmap/               # Task backlog, implementation plan
├── infrastructure/
│   ├── docker/                # Dockerfiles
│   ├── kubernetes/            # K8s manifests
│   └── monitoring/            # Prometheus, Grafana
├── docker-compose.yml
└── .github/workflows/         # CI/CD pipelines
```

---

## Quick Start

### Prerequisites
- Docker and Docker Compose
- Node.js 20+ (for frontend)
- Java 21 (for backend, or use Docker)
- Python 3.10+ (for ML training, optional)

### Using Docker Compose

```bash
git clone https://github.com/yourusername/SynapseGraph.git
cd SynapseGraph
cp .env.example .env
docker compose up -d
```

| Service | URL |
|---------|-----|
| Frontend | http://localhost:3002 |
| Backend API | http://localhost:8081/api/v1 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| AI Service | http://localhost:8000 |
| MailHog | http://localhost:8027 |
| PostgreSQL | localhost:5433 |
| Redis | localhost:6381 |

### Local Development

**Backend:**
```bash
cd apps/backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Frontend:**
```bash
cd apps/frontend
pnpm install
pnpm dev
```

**AI Service:**
```bash
cd apps/ai-service
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**AI Service with OpenAI (instead of mock):**
```bash
cd apps/ai-service
AI_PROVIDER=openai OPENAI_API_KEY=sk-your-key \
  mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**AI Service with Anthropic Claude:**
```bash
cd apps/ai-service
AI_PROVIDER=anthropic ANTHROPIC_API_KEY=sk-ant-your-key \
  mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Test Accounts

| Role | Email | Password |
|------|-------|----------|
| Manager | `manager@test.com` | `TestPass123!` |
| Developer | `dev@test.com` | `TestPass123!` |
| Developer | `dev1@test.com` | `TestPass123!` |
| Developer | `dev2@test.com` | `TestPass123!` |
| Developer | `dev3@test.com` | `TestPass123!` |
| Developer | `dev4@test.com` | `TestPass123!` |
| Developer | `dev5@test.com` | `TestPass123!` |

---

## ML Model Training

### Train with synthetic data (no database needed)
```bash
cd packages/ml-scoring/training
pip install xgboost scikit-learn onnx onnxmltools numpy
python train.py --synthetic-only \
  --output ../../apps/ai-service/src/main/resources/models/gbdt_scoring.onnx
```

### Train with real assignment history
```bash
python train.py \
  --db-url 'postgresql://synapsegraph:synapsegraph_dev@localhost:5433/synapsegraph' \
  --output ../../apps/ai-service/src/main/resources/models/gbdt_scoring.onnx
```

### How the ML model is loaded
The AI service loads the ONNX model at startup from `ai.model.path` (default: `models/gbdt_scoring.onnx`). If the model file is present, GBDT scoring is used. If not, rule-based scoring is used. No configuration change needed — it's automatic.

### Model details
- **Algorithm:** XGBoost Gradient-Boosted Decision Trees
- **Input:** 18 features per (developer, task) pair
- **Output:** P(assignment success) — probability 0 to 1
- **Training:** 200 trees, max depth 6, learning rate 0.1
- **Export:** ONNX format (opset 15), loaded via ONNX Runtime in Java
- **Retraining:** Run `train.py` with `--db-url` to retrain on real feedback data

> **Deep dive:** See [AI Recommendation Guide](docs/ai/ai-recommendation-guide.md) for the full ML pipeline, feature engineering, and model architecture.

---

## Testing the Integrations

### Jira

1. Log in as manager at http://localhost:3002/login
2. Go to Settings -> Integrations
3. Fill the Jira card:
   - **Server URL:** `https://dummy.atlassian.net` (uses dummy data)
   - **Email:** any value
   - **API Token:** any value
   - **Project Key:** `DUMMY`
4. Click **Connect Jira** -> then **Sync**
5. 10 dummy Jira issues are imported as tasks (DUMMY-1 through DUMMY-10)
6. Go to Tasks to see imported tasks, then trigger recommendations

### Slack + GitHub (Full Assignment Flow)

1. Log in as manager, go to Settings -> Integrations
2. **Slack card:** Enter any webhook URL containing "dummy" (e.g. `https://hooks.slack.com/services/DUMMY/test`) -> Connect
3. **GitHub card:** Enter `dummy` as the code -> Connect
4. **GitHub Sync:** Click Sync -> 5 dummy repos imported, skills auto-detected (Java, TypeScript, Python, Docker)
5. Create a task with `githubRepoFullName: devuser1/payment-api` -> dummy GitHub issue created (e.g. `payment-api#309`)
6. Assign a developer -> Slack notification logged with Accept/Decline button action IDs
7. Simulate Slack Accept via webhook:
   ```bash
   curl -X POST http://localhost:8081/api/v1/webhooks/slack/interactive \
     -H "Content-Type: application/json" \
     -d '{"type":"interactive","actions":[{"value":"accept:<taskId>:<assignmentId>"}]}'
   ```
8. Assignment accepted + GitHub issue auto-assigned to developer

For real integrations, use your actual Slack webhook URL, GitHub OAuth token, and Jira API credentials.

---

## Running Tests

```bash
# Backend (40 tests)
cd apps/backend && mvn test

# AI Service (38 tests — including 20 LLM provider tests)
cd apps/ai-service && mvn test

# Frontend
cd apps/frontend && pnpm build
```

### AI Service Test Breakdown

| Test Suite | Tests | What It Covers |
|------------|-------|----------------|
| `OpenAiLlmClientTest` | 10 | Success, null response, no choices, no usage, async, availability (key present/missing/endpoint failure) |
| `AnthropicLlmClientTest` | 10 | Success, null response, no content blocks, multiple text blocks, async, availability (key present/missing) |
| `AiServiceApplicationTests` | 1 | Spring context load |
| `SkillMatchScorerTest` | 8 | Skill scoring edge cases |
| `BandwidthAvailabilityScorerTest` | 9 | Bandwidth scoring edge cases |

Tests use `MockRestServiceServer` to mock HTTP calls — no real API keys needed.

---

## API Overview

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/auth/register` | POST | Register user (DEVELOPER/MANAGER/ADMIN) |
| `/api/v1/auth/login` | POST | Login, returns JWT tokens |
| `/api/v1/auth/me` | GET | Get current user |
| `/api/v1/profiles/me` | GET/PUT | Get/update profile |
| `/api/v1/profiles/me/skills` | GET/POST | List/add skills |
| `/api/v1/profiles/me/bandwidth` | GET/PUT | Get/set bandwidth |
| `/api/v1/profiles/me/career-goals` | GET/PUT | Get/set career goals |
| `/api/v1/tasks` | GET/POST | List/create tasks |
| `/api/v1/tasks/{id}` | GET/PUT/DELETE | Get/update/delete task |
| `/api/v1/tasks/{id}/recommendations` | GET | Get AI recommendations |
| `/api/v1/tasks/{id}/recommendations/regenerate` | POST | Trigger AI scoring |
| `/api/v1/tasks/{id}/recommendations/{recId}/shortlist` | POST | Shortlist a recommendation |
| `/api/v1/tasks/{id}/recommendations/{recId}/feedback` | POST | Submit accept/reject/override |
| `/api/v1/tasks/{id}/assignments` | GET/POST | List/create assignments |
| `/api/v1/tasks/{id}/assignments/{id}/accept` | POST | Developer accepts |
| `/api/v1/tasks/{id}/assignments/{id}/complete` | POST | Manager completes |
| `/api/v1/analytics/team` | GET | Team analytics (MANAGER) |
| `/api/v1/analytics/me` | GET | Self analytics (DEVELOPER) |
| `/api/v1/analytics/org` | GET | Org analytics (ADMIN) |
| `/api/v1/notifications` | GET | List notifications |
| `/api/v1/integrations/jira/connect` | POST | Connect Jira |
| `/api/v1/integrations/jira/sync` | POST | Sync Jira issues |
| `/api/v1/integrations/github/connect` | POST | Connect GitHub |
| `/api/v1/integrations/github/sync` | POST | Sync GitHub repos (skill import) |
| `/api/v1/integrations/github/repos` | GET | List connected repos |
| `/api/v1/integrations/slack/connect` | POST | Connect Slack |
| `/api/v1/webhooks/slack/interactive` | POST | Slack interactive button webhook |
| `/api/v1/webhooks/github` | POST | GitHub PR/issue webhook |
| `/api/v1/ai/health` | GET | AI service health + LLM provider status |
| `/api/v1/ai/recommendations` | POST | Submit recommendation job |
| `/api/v1/ai/recommendations/{jobId}` | GET | Get recommendation job status |

Full API docs at http://localhost:8081/swagger-ui.html when running.

---

## Database Migrations

Flyway manages 16 migrations:

| Version | Description |
|---------|-------------|
| V1 | Create users and roles |
| V2 | Create profiles |
| V3 | Create skills and interests |
| V4 | Create projects and career goals |
| V5 | Create bandwidth and availability |
| V6 | Create tasks and requirements |
| V7 | Create recommendations |
| V8 | Create assignments |
| V9 | Create notifications |
| V10 | Create audit logs and org setting |
| V11 | Create indexes |
| V12 | Seed roles |
| V13 | Seed skills, interests, and settings |
| V14 | Create integrations table |
| V15 | Add external ref to tasks (Jira) |
| V16 | Widen task status column |

---

## Documentation

| Document | Path | Description |
|----------|------|-------------|
| Product Requirements | [docs/prd/PRD.md](docs/prd/PRD.md) | Full PRD with user stories, acceptance criteria |
| System Architecture | [docs/architecture/system-architecture.md](docs/architecture/system-architecture.md) | Component diagram, data flow, service boundaries |
| **AI Recommendation Guide** | [**docs/ai/ai-recommendation-guide.md**](docs/ai/ai-recommendation-guide.md) | **ML pipeline, LLM providers, scoring formulas, prompt engineering, training** |
| AI Agent Architecture | [docs/ai/ai-agent-architecture.md](docs/ai/ai-agent-architecture.md) | AI agent design, conversation flows |
| Database Design | [docs/database/database-design.md](docs/database/database-design.md) | ER diagram, table definitions, indexing strategy |
| API Design | [docs/api/api-design.md](docs/api/api-design.md) | REST conventions, error handling, pagination |
| Task Backlog | [docs/roadmap/task-backlog.md](docs/roadmap/task-backlog.md) | 137 tasks across 8 sprints |
| Implementation Plan | [docs/roadmap/implementation-plan.md](docs/roadmap/implementation-plan.md) | Sprint-by-sprint delivery plan |
| Docker Setup | [docs/deployment/docker-local-dev-setup.md](docs/deployment/docker-local-dev-setup.md) | Local dev environment with Docker |
| CI/CD Pipeline | [docs/deployment/ci-cd-pipeline.md](docs/deployment/ci-cd-pipeline.md) | GitHub Actions build/test/deploy |
| Coding Standards | [docs/architecture/coding-standards.md](docs/architecture/coding-standards.md) | Java, TypeScript, and Python conventions |
| ADRs | [docs/decisions/](docs/decisions/) | Architecture Decision Records |

---

## License

MIT License — see [LICENSE](LICENSE).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines, coding standards, and development setup.
