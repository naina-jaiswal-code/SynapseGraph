# SynapseGraph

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

```
┌─────────────────────────────────────────────────────────────────────┐
│                         SynapseGraph Platform                       │
│                                                                     │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────────────────┐  │
│  │  Frontend    │    │  Backend    │    │  AI Service              │  │
│  │  (Next.js 14)│    │  (Spring    │    │  (Spring Boot)           │  │
│  │              │    │  Boot 3.3)  │    │                          │  │
│  │  - Dashboard │───▶│            │───▶│  ┌──────────────────┐   │  │
│  │  - Profiles  │    │  - Auth    │    │  │  GBDT Scoring    │   │  │
│  │  - Tasks     │◀───│  - Tasks   │◀───│  │  Engine (XGBoost │   │  │
│  │  - Recs      │    │  - Profiles│    │  │  via ONNX)       │   │  │
│  │  - Analytics │    │  - Match   │    │  └──────────────────┘   │  │
│  │  - Integr.   │    │  - Notif   │    │  ┌──────────────────┐   │  │
│  │              │    │  - Analytics│   │  │  LLM Explanation  │   │  │
│  └─────────────┘    └─────────────┘    │  │  Generator       │   │  │
│                         │              │  │  (Ollama/OpenAI)  │   │  │
│                    ┌────┴────┐         │  └──────────────────┘   │  │
│                    │PostgreSQL│        └─────────────────────────┘  │
│                    │Redis    │                                         │
│                    └─────────┘                                        │
└─────────────────────────────────────────────────────────────────────┘
```

### Three Services

| Service | Port | Tech | Role |
|---------|------|------|------|
| **Frontend** | 3002 | Next.js 14, React 18, TypeScript, Tailwind, shadcn/ui | User interface for managers and developers |
| **Backend** | 8081 | Spring Boot 3.3, Java 21, JPA/Hibernate, Flyway | Core API, auth, task management, notifications, analytics |
| **AI Service** | 8000 | Spring Boot 3.3, ONNX Runtime, Ollama | ML scoring + LLM explanations |

### Data Layer

| Store | Tech | Purpose |
|-------|------|---------|
| PostgreSQL 16 | Primary database | Users, profiles, tasks, recommendations, assignments, notifications |
| Redis 7.2 | Cache + rate limiting | Rate limiting, session data, caching |
| Ollama | Local LLM server | Runs Qwen2.5:14b for explanation generation (free, offline) |

---

## AI/ML Pipeline — How Recommendations Work

### Overview

```
Manager creates task with required skills
        │
        ▼
Backend triggers recommendation generation (async)
        │
        ▼
AI Service fetches all developer profiles from backend
        │
        ▼
┌─────────────────────────────────────────────┐
│         For each developer:                  │
│                                              │
│  1. ML scores 18 features via XGBoost       │
│  2. 6 dimension scores computed              │
│  3. Composite score = ML probability (0-100)│
│  4. Confidence level determined              │
│  5. LLM generates explanation in plain text  │
└─────────────────────────────────────────────┘
        │
        ▼
Ranked list returned to backend, persisted, manager notified
        │
        ▼
Manager reviews: shortlist / accept / reject / override
        │
        ▼
Feedback stored → used to retrain ML model
```

### The Six Scoring Dimensions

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
- **Real** — loads historical assignment outcomes from PostgreSQL (label = 1 if completed with rating ≥ 3, label = 0 if declined/cancelled/low rating)

**Inference:** ONNX Runtime in Java — the trained model is exported as `.onnx` and loaded at AI service startup. All candidates are scored in a single batch inference call.

**Retraining:** When managers accept/reject/override recommendations, the feedback is stored. Running `train.py` with `--db-url` retrains the model on real outcomes, making it smarter over time.

### LLM Explanations

After ML scoring, the LLM (Ollama/Qwen2.5 locally, or OpenAI/Anthropic in production) generates a human-readable explanation for each top candidate:

**LLM receives:**
- Task title, description, required skills
- Developer name, title, skills, recent projects, career goals, bandwidth
- Per-dimension scores (skill match: 87/100, experience: 65/100, etc.)

**LLM returns:**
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

**Provider architecture:**
```
LlmClientFactory
├── OllamaLlmClient    → Local, free, offline (qwen2.5:14b)
├── MockLlmClient      → Static response for development
└── [Extensible]        → OpenAI GPT-4o, Anthropic Claude
```

Circuit breaker + retry via Resilience4j (50% failure threshold, 3 retries with exponential backoff).

### Confidence Levels

| Level | Criteria | Meaning |
|-------|----------|---------|
| **HIGH** | Profile > 70% complete AND skill match > 70 AND has assignment history | High data quality, confident recommendation |
| **MEDIUM** | Profile > 40% OR skill match > 50 | Moderate — some data missing |
| **LOW** | Neither | Low confidence — profile may be incomplete |

### Feedback Loop

```
         ┌──────────────────────────────────────────┐
         │                                          │
         ▼                                          │
   Generate Recommendations                         │
         │                                          │
         ▼                                          │
   Manager Reviews                                 │
         │                                         │
    ┌────┴────┐                                   │
    │         │                                    │
    ▼         ▼                                    │
  Accept   Reject/Override                        │
    │         │                                    │
    │         │  reason: "not enough AWS exp"       │
    │         │                                    │
    ▼         ▼                                    │
   Feedback stored in DB                           │
         │                                         │
         ▼                                         │
   Retrain GBDT model                              │
   (learns AWS experience matters more)─────────────────┘
```

**Tracked metrics:**
- Top-1 acceptance rate (how often #1 pick was accepted)
- Top-3 acceptance rate
- Override rate (how often manager chose someone else)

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
- **External Integrations** — GitHub (skill detection from repos), Jira (task import), Slack (notifications).
- **Audit Logging** — All entity changes tracked with created_by, updated_by, and version fields.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | Next.js 14, React 18, TypeScript (strict), Tailwind CSS, shadcn/ui, Zustand, SWR, React Hook Form, Zod |
| Backend | Spring Boot 3.3, Java 21, JPA/Hibernate, Flyway, Spring Security, JWT, OAuth2 |
| AI Service | Spring Boot 3.3, Java 21, ONNX Runtime, Resilience4j, Ollama |
| ML Pipeline | Python 3.10+, XGBoost, scikit-learn, ONNX, onnxmltools |
| Database | PostgreSQL 16 |
| Cache | Redis 7.2 |
| LLM | Ollama (Qwen2.5:14b local) / OpenAI / Anthropic (pluggable) |
| Infra | Docker, Docker Compose, GitHub Actions, Kubernetes (Helm charts ready) |

---

## Monorepo Structure

```
SynapseGraph/
├── apps/
│   ├── frontend/              # Next.js 14 + TypeScript
│   ├── backend/               # Spring Boot (auth, tasks, profiles, analytics)
│   └── ai-service/            # AI scoring + LLM explanations
├── packages/
│   ├── ml-scoring/            # Python ML training pipeline (XGBoost → ONNX)
│   │   └── training/
│   │       ├── features.py    # 18-feature extraction
│   │       └── train.py       # Model training + ONNX export
│   ├── api-contracts/         # OpenAPI specs
│   └── shared-types/          # Shared TypeScript types
├── database/
│   ├── migrations/            # Flyway SQL migrations (V1–V16)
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

---

## Testing the Jira Integration

1. Log in as manager at http://localhost:3002/login
2. Go to Settings → Integrations
3. Fill the Jira card:
   - **Server URL:** `https://dummy.atlassian.net` (uses dummy data)
   - **Email:** any value
   - **API Token:** any value
   - **Project Key:** `DUMMY`
4. Click **Connect Jira** → then **Sync**
5. 10 dummy Jira issues are imported as tasks (DUMMY-1 through DUMMY-10)
6. Go to Tasks to see imported tasks, then trigger recommendations

For real Jira, use your actual Atlassian URL, email, and API token from https://id.atlassian.com/manage-profile/security/api-tokens.

---

## Running Tests

```bash
# Backend (40 tests)
cd apps/backend && mvn test

# AI Service (18 tests)
cd apps/ai-service && mvn test

# Frontend
cd apps/frontend && pnpm build
```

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
| `/api/v1/integrations/slack/connect` | POST | Connect Slack |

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
| V10 | Create audit logs and org settings |
| V11 | Create indexes |
| V12 | Seed roles |
| V13 | Seed skills, interests, and settings |
| V14 | Create integrations table |
| V15 | Add external ref to tasks (Jira) |
| V16 | Widen task status column |

---

## Documentation

| Document | Path |
|----------|------|
| Product Requirements | [docs/prd/PRD.md](docs/prd/PRD.md) |
| System Architecture | [docs/architecture/system-architecture.md](docs/architecture/system-architecture.md) |
| AI Recommendation Guide | [docs/ai/ai-recommendation-guide.md](docs/ai/ai-recommendation-guide.md) |
| AI Agent Architecture | [docs/ai/ai-agent-architecture.md](docs/ai/ai-agent-architecture.md) |
| Database Design | [docs/database/database-design.md](docs/database/database-design.md) |
| API Design | [docs/api/api-design.md](docs/api/api-design.md) |
| Task Backlog | [docs/roadmap/task-backlog.md](docs/roadmap/task-backlog.md) |
| Implementation Plan | [docs/roadmap/implementation-plan.md](docs/roadmap/implementation-plan.md) |
| Docker Setup | [docs/deployment/docker-local-dev-setup.md](docs/deployment/docker-local-dev-setup.md) |
| CI/CD Pipeline | [docs/deployment/ci-cd-pipeline.md](docs/deployment/ci-cd-pipeline.md) |
| Coding Standards | [docs/architecture/coding-standards.md](docs/architecture/coding-standards.md) |
| ADRs | [docs/decisions/](docs/decisions/) |

---

## License

MIT License — see [LICENSE](LICENSE).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines, coding standards, and development setup.
