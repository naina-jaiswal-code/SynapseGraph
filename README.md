# SynapseGraph

**AI-Powered Engineering Talent Intelligence Platform**

SynapseGraph reduces the communication gap between engineering managers and developers. Managers discover the best engineer for a task using AI based on skills, interests, previous projects, bandwidth, availability, and career goals. Developers maintain professional profiles while the AI recommends opportunities aligned with their interests.

---

## Quick Start

```bash
git clone <repo-url> SynapseGraph
cd SynapseGraph
cp .env.example .env
docker compose up -d
```

| Service | URL |
|---------|-----|
| Frontend | http://localhost:3000 |
| Backend API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| AI Service | http://localhost:8000 |
| MailHog (email testing) | http://localhost:8025 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |
| Ollama (LLM) | http://localhost:11434 |

See [Docker & Local Dev Setup](docs/deployment/docker-local-dev-setup.md) for detailed instructions.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | Next.js 14, React 18, TypeScript, Tailwind CSS, shadcn/ui |
| Backend | Spring Boot 3.3, Java 21, JPA/Hibernate |
| AI Service | Spring Boot, pluggable LLM client (Ollama / OpenAI / Anthropic) |
| Database | PostgreSQL 16 |
| Cache/Queue | Redis 7.2 |
| Auth | Spring Security + JWT (swappable to Keycloak/OIDC) |
| Infra | Docker, Docker Compose, Kubernetes, GitHub Actions |

---

## Monorepo Structure

```
SynapseGraph/
├── apps/
│   ├── frontend/          # Next.js + TypeScript
│   ├── backend/           # Spring Boot
│   └── ai-service/        # AI Agent Service
├── packages/
│   ├── api-contracts/     # OpenAPI specs / shared DTOs
│   ├── shared-types/      # Shared models and constants
│   └── ui/                # Shared UI components (future)
├── infrastructure/
│   ├── docker/
│   ├── kubernetes/
│   ├── terraform/
│   └── monitoring/
├── database/
│   ├── migrations/
│   ├── seed/
│   └── schema/
├── docs/
│   ├── prd/
│   ├── architecture/
│   ├── api/
│   ├── database/
│   ├── ai/
│   ├── testing/
│   ├── deployment/
│   ├── decisions/         # ADRs
│   └── roadmap/
├── scripts/
│   ├── dev/
│   ├── build/
│   └── release/
├── .github/workflows/
├── docker-compose.yml
├── .env.example
├── CONTRIBUTING.md
└── LICENSE
```

---

## Documentation

| Document | Path |
|----------|------|
| Product Requirements Document | [docs/prd/PRD.md](docs/prd/PRD.md) |
| Functional Requirements | [docs/prd/functional-requirements.md](docs/prd/functional-requirements.md) |
| Non-Functional Requirements | [docs/prd/non-functional-requirements.md](docs/prd/non-functional-requirements.md) |
| User Personas & Stories | [docs/prd/personas-and-stories.md](docs/prd/personas-and-stories.md) |
| System Architecture | [docs/architecture/system-architecture.md](docs/architecture/system-architecture.md) |
| AI Agent Architecture | [docs/ai/ai-agent-architecture.md](docs/ai/ai-agent-architecture.md) |
| Database Design | [docs/database/database-design.md](docs/database/database-design.md) |
| API Design | [docs/api/api-design.md](docs/api/api-design.md) |
| Frontend Design System | [docs/architecture/frontend-design-system.md](docs/architecture/frontend-design-system.md) |
| Task Backlog & Milestones | [docs/roadmap/task-backlog.md](docs/roadmap/task-backlog.md) |
| Docker & Local Dev Setup | [docs/deployment/docker-local-dev-setup.md](docs/deployment/docker-local-dev-setup.md) |
| CI/CD Pipeline | [docs/deployment/ci-cd-pipeline.md](docs/deployment/ci-cd-pipeline.md) |
| Coding Standards | [docs/architecture/coding-standards.md](docs/architecture/coding-standards.md) |

---

## Development

### Backend

```bash
cd apps/backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Frontend

```bash
cd apps/frontend
pnpm install
pnpm dev
```

### AI Service

```bash
cd apps/ai-service
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Run Tests

```bash
# Backend
cd apps/backend && mvn verify

# Frontend
cd apps/frontend && pnpm test:coverage

# AI Service
cd apps/ai-service && mvn verify
```

---

## License

This project is licensed under the MIT License — see [LICENSE](LICENSE).

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines and coding standards.
