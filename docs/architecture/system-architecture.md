# System Architecture

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. Architecture Overview

SynapseGraph follows a **modular monolith** architecture on the backend with a clear path to microservice extraction. The system comprises three application services, two data stores, and supporting infrastructure, all orchestrated via Docker Compose for local development and Kubernetes for production.

### C4 Level 1 — System Context

```mermaid
graph TB
    subgraph Users
        DevUser[Developer User]
        MgrUser[Manager User]
        AdminUser[Admin User]
    end

    subgraph SG[SynapseGraph System]
        Frontend[Frontend<br/>Next.js]
        Backend[Backend<br/>Spring Boot]
        AIService[AI Service<br/>Agent]
        Postgres[(PostgreSQL)]
        Redis[(Redis)]
        LLM[LLM Provider<br/>Ollama/API]
        SMTP[SMTP / Mail Service]
    end

    subgraph External[External Integrations - Phase 2+]
        GitHub[GitHub API]
        Jira[Jira API]
        Slack[Slack API]
    end

    DevUser --> Frontend
    MgrUser --> Frontend
    AdminUser --> Frontend

    Frontend -->|HTTPS/REST| Backend
    Backend -->|HTTP/REST| AIService
    Backend -->|JDBC| Postgres
    Backend -->|TCP| Redis
    AIService -->|HTTP/REST| LLM
    Backend -->|SMTP| SMTP

    Backend -.->|Phase 2+| GitHub
    Backend -.->|Phase 2+| Jira
    Backend -.->|Phase 2+| Slack
```

### C4 Level 2 — Container Diagram

```mermaid
graph TB
    subgraph FrontendContainer[Frontend — Next.js 14 / React 18]
        AuthPages[Auth Pages]
        ProfilePages[Profile Pages]
        MgrDashboard[Manager Dashboard]
        AIRecsView[AI Recs View]
        APIClient[API Client<br/>fetch/SWR]
        AuthPages --> APIClient
        ProfilePages --> APIClient
        MgrDashboard --> APIClient
        AIRecsView --> APIClient
    end

    subgraph BackendContainer[Backend — Spring Boot 3.3 / Java 21]
        ApiLayer[API Layer<br/>Auth | Profile | Skill | Task | Assignment | Analytics]
        AppLayer[Application / Service Layer<br/>AuthService | ProfileService | TaskService | RecSvc]
        DomainLayer[Domain / Repository Layer<br/>JPA Repos | Redis Ops | AI Client | Email Client]
        ApiLayer -->|depends on| AppLayer
        AppLayer -->|depends on| DomainLayer
    end

    subgraph AIServiceContainer[AI Service — Spring Boot / Python FastAPI]
        Scoring[Scoring Engine]
        LLMClient[Llm Client<br/>Pluggable]
        Explanation[Explanation Generator]
        Scoring --> LLMClient
        Scoring --> Explanation
    end

    Postgres[(PostgreSQL<br/>Data)]
    RedisDB[(Redis<br/>Cache/Queue)]
    Ollama[(Ollama<br/>LLM local)]

    APIClient -->|HTTPS / JSON| ApiLayer
    ApiLayer --> Postgres
    ApiLayer --> RedisDB
    AppLayer -->|HTTP/REST| Scoring
    LLMClient --> Ollama
```

---

## 2. Architectural Principles

### 2.1 Clean Architecture (Backend)

The backend follows Clean Architecture with strict layer dependency rules:

```mermaid
graph TB
    subgraph CleanArch[Clean Architecture Layers]
        direction TB
        Presentation[Presentation Layer<br/>Controllers, DTOs, Validators]
        Application[Application Layer<br/>Services, Use Cases, Interfaces]
        Domain[Domain Layer<br/>Entities, Value Objects, Domain Events, Enums]
        Infrastructure[Infrastructure Layer<br/>JPA Repos, Redis, AI Client, Email, Config, Security]
    end

    Presentation -->|depends on| Application
    Application -->|depends on| Domain
    Infrastructure -.->|implements interfaces| Application
    Infrastructure -.->|implements entities| Domain
```

**Dependency Rule**: Dependencies point inward only. Domain has zero external dependencies. Infrastructure implements interfaces defined in Application layer.

### 2.2 SOLID Principles

| Principle | Application |
|-----------|-------------|
| **S**RP | Each service class has one responsibility (e.g., `ProfileService` manages profiles only) |
| **O**CP | Strategy pattern for AI providers (new providers added without modifying existing code) |
| **L**SP | Repository interfaces are substitutable (JPA, in-memory test implementations) |
| **I**SP | Segregated interfaces (e.g., `ReadableProfileRepository`, `WritableProfileRepository`) |
| **D**IP | Services depend on interfaces, not concrete implementations (DI via Spring) |

### 2.3 Domain-Driven Design

Bounded contexts identified:

| Bounded Context | Responsibility | Key Aggregates |
|-----------------|----------------|----------------|
| **Identity & Access** | User management, auth, roles | User, Role, Session |
| **Profile** | Developer profiles, skills, interests | Profile, Skill, Interest, Project |
| **Talent Matching** | Tasks, recommendations, assignments | Task, Recommendation, Assignment |
| **Notification** | In-app and email notifications | Notification, NotificationPreference |
| **Analytics** | Reporting and metrics | Report, Metric |
| **Integration** | External system connections | GitHubConnection, JiraConnection |

---

## 3. Backend Architecture

### 3.1 Module Structure

```
apps/backend/
├── src/main/java/com/synapsegraph/
│   ├── SynapseGraphApplication.java          # Entry point
│   │
│   ├── config/                               # Configuration
│   │   ├── SecurityConfig.java
│   │   ├── RedisConfig.java
│   │   ├── JpaConfig.java
│   │   ├── OpenApiConfig.java
│   │   ├── AiServiceConfig.java
│   │   └── AsyncConfig.java
│   │
│   ├── common/                              # Cross-cutting concerns
│   │   ├── exception/                        # Exception handling
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   ├── BusinessException.java
│   │   │   ├── EntityNotFoundException.java
│   │   │   └── ErrorCode.java
│   │   ├── dto/                             # Shared DTOs
│   │   │   ├── ApiResponse.java
│   │   │   ├── PageResponse.java
│   │   │   └── ErrorResponse.java
│   │   ├── security/                        # Security utilities
│   │   │   ├── JwtTokenProvider.java
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   ├── CustomUserDetailsService.java
│   │   │   └── SecurityUtils.java
│   │   ├── audit/                           # Audit logging
│   │   │   ├── AuditLogAspect.java
│   │   │   ├── Auditable.java
│   │   │   └── AuditLogEntry.java
│   │   └── util/                            # Utilities
│   │       ├── ValidationUtils.java
│   │       └── DateUtils.java
│   │
│   ├── identity/                            # Identity & Access context
│   │   ├── controller/
│   │   │   ├── AuthController.java
│   │   │   └── UserController.java
│   │   ├── service/
│   │   │   ├── AuthService.java
│   │   │   ├── UserService.java
│   │   │   └── EmailVerificationService.java
│   │   ├── domain/
│   │   │   ├── User.java
│   │   │   ├── Role.java
│   │   │   ├── UserRole.java
│   │   │   └── AccountStatus.java
│   │   ├── repository/
│   │   │   ├── UserRepository.java
│   │   │   └── RoleRepository.java
│   │   └── dto/
│   │       ├── LoginRequest.java
│   │       ├── RegisterRequest.java
│   │       ├── TokenResponse.java
│   │       └── UserResponse.java
│   │
│   ├── profile/                             # Profile context
│   │   ├── controller/
│   │   │   ├── ProfileController.java
│   │   │   ├── SkillController.java
│   │   │   └── InterestController.java
│   │   ├── service/
│   │   │   ├── ProfileService.java
│   │   │   ├── SkillService.java
│   │   │   ├── InterestService.java
│   │   │   └── ProfileCompletenessService.java
│   │   ├── domain/
│   │   │   ├── Profile.java
│   │   │   ├── DeveloperSkill.java
│   │   │   ├── Skill.java
│   │   │   ├── ProficiencyLevel.java
│   │   │   ├── Interest.java
│   │   │   ├── DeveloperInterest.java
│   │   │   ├── CareerGoal.java
│   │   │   └── Project.java
│   │   ├── repository/
│   │   │   ├── ProfileRepository.java
│   │   │   ├── SkillRepository.java
│   │   │   └── InterestRepository.java
│   │   └── dto/
│   │       ├── ProfileRequest.java
│   │       ├── ProfileResponse.java
│   │       ├── SkillRequest.java
│   │       └── SkillResponse.java
│   │
│   ├── matching/                            # Talent Matching context
│   │   ├── controller/
│   │   │   ├── TaskController.java
│   │   │   ├── RecommendationController.java
│   │   │   └── AssignmentController.java
│   │   ├── service/
│   │   │   ├── TaskService.java
│   │   │   ├── RecommendationService.java
│   │   │   ├── AssignmentService.java
│   │   │   └── ScoringService.java
│   │   ├── domain/
│   │   │   ├── Task.java
│   │   │   ├── TaskStatus.java
│   │   │   ├── TaskComplexity.java
│   │   │   ├── TaskRequirement.java
│   │   │   ├── Recommendation.java
│   │   │   ├── RecommendationDimension.java
│   │   │   ├── RecommendationFeedback.java
│   │   │   ├── Assignment.java
│   │   │   ├── AssignmentStatus.java
│   │   │   └── Bandwidth.java
│   │   ├── repository/
│   │   │   ├── TaskRepository.java
│   │   │   ├── RecommendationRepository.java
│   │   │   └── AssignmentRepository.java
│   │   └── dto/
│   │       ├── TaskRequest.java
│   │       ├── TaskResponse.java
│   │       ├── RecommendationResponse.java
│   │       └── AssignmentRequest.java
│   │
│   ├── notification/                        # Notification context
│   │   ├── controller/
│   │   │   └── NotificationController.java
│   │   ├── service/
│   │   │   ├── NotificationService.java
│   │   │   ├── EmailNotificationService.java
│   │   │   └── InAppNotificationService.java
│   │   ├── domain/
│   │   │   ├── Notification.java
│   │   │   ├── NotificationType.java
│   │   │   └── NotificationPreference.java
│   │   ├── repository/
│   │   │   └── NotificationRepository.java
│   │   └── dto/
│   │       └── NotificationResponse.java
│   │
│   ├── analytics/                           # Analytics context
│   │   ├── controller/
│   │   │   └── AnalyticsController.java
│   │   ├── service/
│   │   │   ├── TeamAnalyticsService.java
│   │   │   └── OrgAnalyticsService.java
│   │   ├── dto/
│   │   │   ├── TeamAnalyticsResponse.java
│   │   │   └── OrgAnalyticsResponse.java
│   │   └── repository/
│   │       └── AnalyticsRepository.java
│   │
│   └── integration/                         # External integration context
│       ├── controller/
│       │   └── IntegrationController.java
│       ├── service/
│       │   ├── GitHubIntegrationService.java
│       │   ├── JiraIntegrationService.java
│       │   └── SlackIntegrationService.java
│       ├── domain/
│       │   ├── Integration.java
│       │   └── IntegrationType.java
│       └── repository/
│           └── IntegrationRepository.java
│
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   ├── application-prod.yml
│   ├── db/migration/                        # Flyway migrations
│   │   └── V1__init_schema.sql
│   ├── templates/                           # Email templates
│   └── static/                              # Static resources (OpenAPI UI)
│
└── src/test/java/com/synapsegraph/
    ├── identity/
    ├── profile/
    ├── matching/
    ├── notification/
    ├── analytics/
    └── integration/
```

### 3.2 Request Flow

```mermaid
flowchart TD
    A[Client Request] --> B[JwtAuthenticationFilter]
    B -->|validates JWT| C[SecurityContext]
    C --> D[Controller]
    D -->|validates input| E[Service]
    E --> F{Repository / AI Client / Redis}
    F --> G[Domain Entity]
    G --> H[ApiResponse]
    H -->|serialized to JSON| I[AuditLogAspect]
    I -->|logs mutation| J[Audit Log Table]
    J --> K[Client Response]
```

### 3.3 Cross-Cutting Concerns

| Concern            | Implementation                                      |
|--------------------|------------------------------------------------------|
| Authentication     | Spring Security + JWT filter chain                   |
| Authorization      | `@PreAuthorize` annotations + method-level security  |
| Audit Logging      | AOP aspect intercepting `@Auditable` methods         |
| Error Handling     | `@RestControllerAdvice` global exception handler     |
| Validation         | Jakarta Validation (`@Valid`, `@NotBlank`, etc.)      |
| Pagination         | Spring Data `Pageable` + custom `PageResponse<T>`    |
| Rate Limiting      | Redis-based token bucket (per-user, per-IP)           |
| Correlation ID     | MDC + servlet filter propagating `X-Correlation-Id`   |
| Logging            | SLF4J + Logback (JSON format via Logstash encoder)    |
| Caching            | Spring Cache + Redis (`@Cacheable`, `@CacheEvict`)    |
| Async Processing   | Spring `@Async` + ThreadPoolTaskExecutor              |
| Database Migrations| Flyway (versioned SQL scripts)                         |

---

## 4. Frontend Architecture

### 4.1 Application Structure

```
apps/frontend/
├── src/
│   ├── app/                              # Next.js App Router
│   │   ├── (auth)/                       # Auth route group
│   │   │   ├── login/
│   │   │   │   └── page.tsx
│   │   │   ├── register/
│   │   │   │   └── page.tsx
│   │   │   ├── forgot-password/
│   │   │   │   └── page.tsx
│   │   │   └── layout.tsx
│   │   ├── (dashboard)/                  # Authenticated route group
│   │   │   ├── profile/
│   │   │   │   ├── page.tsx
│   │   │   │   └── edit/
│   │   │   │       └── page.tsx
│   │   │   ├── tasks/
│   │   │   │   ├── page.tsx
│   │   │   │   └── [id]/
│   │   │   │       └── page.tsx
│   │   │   ├── recommendations/
│   │   │   │   └── [taskId]/
│   │   │   │       └── page.tsx
│   │   │   ├── dashboard/
│   │   │   │   └── page.tsx
│   │   │   ├── analytics/
│   │   │   │   └── page.tsx
│   │   │   ├── settings/
│   │   │   │   └── page.tsx
│   │   │   └── layout.tsx                # Dashboard shell (sidebar, header)
│   │   ├── layout.tsx                     # Root layout
│   │   ├── page.tsx                       # Landing page
│   │   └── globals.css                    # Tailwind + global styles
│   │
│   ├── components/
│   │   ├── ui/                            # shadcn/ui components
│   │   ├── layout/                        # Layout components
│   │   │   ├── Sidebar.tsx
│   │   │   ├── Header.tsx
│   │   │   └── PageContainer.tsx
│   │   ├── auth/                          # Auth components
│   │   ├── profile/                       # Profile components
│   │   ├── task/                          # Task components
│   │   ├── recommendation/               # Recommendation components
│   │   ├── analytics/                     # Analytics components
│   │   └── common/                        # Shared components
│   │       ├── DataTable.tsx
│   │       ├── LoadingState.tsx
│   │       ├── ErrorState.tsx
│   │       └── EmptyState.tsx
│   │
│   ├── lib/
│   │   ├── api/                           # API client
│   │   │   ├── client.ts                  # Fetch wrapper
│   │   │   ├── auth.ts                    # Auth API
│   │   │   ├── profile.ts                 # Profile API
│   │   │   ├── task.ts                    # Task API
│   │   │   └── recommendation.ts         # Recommendation API
│   │   ├── hooks/                         # Custom React hooks
│   │   │   ├── useAuth.ts
│   │   │   ├── useProfile.ts
│   │   │   └── useTask.ts
│   │   ├── stores/                        # Zustand stores
│   │   │   ├── authStore.ts
│   │   │   └── notificationStore.ts
│   │   ├── types/                         # TypeScript types
│   │   └── utils/                         # Utility functions
│   │
│   └── middleware.ts                      # Auth middleware (route protection)
│
├── public/
├── next.config.js
├── tailwind.config.ts
├── tsconfig.json
└── package.json
```

### 4.2 Frontend Patterns

| Pattern               | Implementation                                |
|-----------------------|------------------------------------------------|
| Routing               | Next.js App Router (file-based)                |
| State Management      | Zustand for global state, SWR for server state  |
| API Client            | Custom fetch wrapper with interceptors         |
| Form Handling         | React Hook Form + Zod validation               |
| Styling               | Tailwind CSS + shadcn/ui component library     |
| Auth Protection       | Middleware-based route guard + token refresh    |
| Error Boundaries      | React Error Boundaries per route segment        |
| Loading States        | Suspense boundaries + skeleton components      |
| Toast Notifications   | Sonner (via shadcn/ui)                          |

### 4.3 Authentication Flow (Frontend)

```mermaid
flowchart TD
    A[User submits login form] --> B[POST /api/v1/auth/login]
    B --> C[tokens: access in response, refresh in httpOnly cookie]
    C --> D[Store access token in memory - Zustand]
    D --> E[Redirect to dashboard]
    E --> F[API client attaches Authorization: Bearer token]
    F --> G{API Request}
    G -->|401 response| H[POST /api/v1/auth/refresh]
    H --> I{Refresh success?}
    I -->|yes| G
    I -->|no| J[Redirect to /login]
    G -->|200| K[Return response data]
```

---

## 5. AI Service Architecture

(Detailed in `docs/ai/ai-agent-architecture.md`)

### Summary

The AI service is a standalone service that:
1. Receives scoring requests from the backend via internal API.
2. Queries the backend for candidate developer profiles and task requirements.
3. Computes multidimensional scores using a weighted scoring engine.
4. Calls the LLM provider for natural-language explanations.
5. Returns structured recommendation results to the backend.

The LLM provider is pluggable: Ollama for local dev, OpenAI/Anthropic for production.

---

## 6. Data Architecture

### 6.1 Databases

| Store       | Purpose                                           | Technology  |
|-------------|---------------------------------------------------|-------------|
| PostgreSQL  | Primary data store for all domain entities         | PostgreSQL 16 |
| Redis       | Session cache, rate limiting, token blacklist, job queue | Redis 7.2 |

### 6.2 Caching Strategy

| Data                    | Cache TTL    | Eviction               |
|-------------------------|--------------|-------------------------|
| User session            | 15 min       | On logout / token revoke|
| Rate limit counters     | 60 sec       | Auto-expiry             |
| Profile (read-heavy)    | 5 min        | On profile update       |
| Skill taxonomy          | 1 hour       | On taxonomy change       |
| Recommendation results  | Until invalidated | On task requirement change |
| Account lockout         | 15 min       | Auto-expiry             |

### 6.3 Database Migrations

- Flyway manages schema evolution.
- Migrations are versioned (`V{number}__{description}.sql`).
- Never modify applied migrations; create new ones for changes.
- Migrations run automatically on application startup in dev; manually in prod.

---

## 7. Security Architecture

### 7.1 Authentication Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant AC as Auth Controller
    participant JF as JwtAuth Filter
    participant SC as Security Context
    participant CO as Controller (@PreAuth)

    Note over C,AC: Step 1 & 2 — Login
    C->>AC: 1. Login (email, password)
    AC-->>C: 2. JWT Access + Refresh Token

    Note over C,CO: Step 3 & 4 — API Request
    C->>JF: 3. API Request + Bearer Token
    JF->>JF: validates token
    JF->>SC: set SecurityContext
    SC->>CO: 4. dispatch to controller
    CO-->>C: 4. API Response
```

### 7.2 Authorization Matrix

| Resource        | DEVELOPER         | MANAGER           | ADMIN             |
|-----------------|-------------------|-------------------|-------------------|
| Own profile     | Read, Write       | Read, Write       | Read, Write       |
| Others' profile | Read (summary)    | Read (full, team) | Read (full, all)  |
| Tasks           | Read (assigned)   | Read, Write (own) | Read, Write (all) |
| Recommendations | Read (if assigned)| Read, Write       | Read, Write       |
| Assignments     | Accept/Decline    | Create, Complete  | All               |
| Users           | Read (self)       | Read (team)       | Read, Write (all) |
| Roles           | Read (self)       | Read              | Read, Write       |
| Audit Logs      | —                 | —                 | Read              |
| Org Settings    | Read (limited)    | Read (limited)    | Read, Write       |

---

## 8. Deployment Architecture

### 8.1 Local Development (Docker Compose)

```mermaid
graph TB
    subgraph DockerCompose[Docker Compose]
        Frontend[frontend<br/>:3000]
        Backend[backend<br/>:8080]
        AIService[ai-svc<br/>:8000]
        Ollama[ollama<br/>:11434]
        Postgres[(postgresql<br/>:5432)]
        Redis[(redis<br/>:6379)]
    end

    Frontend -->|API| Backend
    Backend -->|JDBC| Postgres
    Backend -->|TCP| Redis
    Backend -->|HTTP| AIService
    AIService -->|HTTP| Ollama
```

### 8.2 Production (Kubernetes)

```mermaid
graph TB
    subgraph K8s[Kubernetes Cluster]
        Ingress[Ingress Controller<br/>TLS termination, routing]
        FrontendDep[Frontend<br/>Deployment<br/>2+ replicas]
        BackendDep[Backend<br/>Deployment<br/>2+ replicas]
        AIDep[AI Service<br/>Deployment<br/>1+ replicas HPA scaled]
        PostgresSS[(PostgreSQL<br/>StatefulSet / managed)]
        RedisSS[(Redis<br/>StatefulSet / managed)]
        OllamaDep[Ollama<br/>Deploy + GPU node)]
        SMTPRelay[SMTP Relay<br/>external]
    end

    Ingress --> FrontendDep
    Ingress --> BackendDep
    BackendDep --> AIDep
    BackendDep --> PostgresSS
    BackendDep --> RedisSS
    AIDep --> OllamaDep
    BackendDep --> SMTPRelay
```

---

## 9. Integration Architecture

### 9.1 Internal Communication

| From → To           | Protocol   | Pattern           |
|---------------------|------------|-------------------|
| Frontend → Backend  | HTTPS/REST | Synchronous       |
| Backend → AI Service| HTTP/REST  | Asynchronous (job) |
| Backend → Database  | TCP/JDBC   | Synchronous       |
| Backend → Redis     | TCP/Redis  | Synchronous       |
| AI Service → LLM    | HTTP/REST  | Synchronous       |

### 9.2 External Integrations (Phase 2+)

| Integration | Protocol        | Direction  | Trigger            |
|-------------|-----------------|------------|--------------------|
| GitHub API  | HTTPS/REST      | Outbound   | Scheduled + on-demand |
| Jira API    | HTTPS/REST      | Bidirectional | Event-driven       |
| Slack API   | HTTPS/Webhooks  | Outbound   | Event-driven       |
| SMTP        | SMTP/SMTPS      | Outbound   | Event-driven       |

---

## 10. Technology Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Backend framework | Spring Boot 3.3 | Mature, enterprise-grade, excellent DI, JPA, Security, Actuator |
| Java version | 21 (LTS) | Virtual threads, pattern matching, records |
| ORM | JPA/Hibernate | Standard, well-supported, good for domain modeling |
| DB migrations | Flyway | Reliable, version-controlled, reproducible |
| Caching | Redis + Spring Cache | Fast, versatile, supports rate limiting + queues |
| Auth | Spring Security + JWT | Self-contained, no external IdP needed for MVP |
| API docs | springdoc-openapi | Auto-generates OpenAPI 3.0 from code |
| Frontend framework | Next.js 14 (App Router) | SSR/SSG, file-based routing, excellent DX |
| State management | Zustand + SWR | Minimal, performant, good separation of client/server state |
| UI components | shadcn/ui | Accessible, customizable, not a dependency lock-in |
| Styling | Tailwind CSS | Utility-first, consistent, fast iteration |
| Form handling | React Hook Form + Zod | Performant, type-safe validation |
| AI orchestration | Custom pluggable client | Provider-agnostic, no vendor lock-in |
| LLM (local) | Ollama | Easy setup, supports open-source models |
| Containerization | Docker + Docker Compose | Standard, reproducible local dev |
| Orchestration | Kubernetes | Industry standard for production |
| CI/CD | GitHub Actions | Integrated with GitHub, good ecosystem |

---

## 11. Architecture Decision Records (ADRs)

ADRs are stored in `docs/decisions/` and follow the template:

- **ADR-001**: Use Spring Security + JWT instead of external IdP for MVP
- **ADR-002**: Use modular monolith instead of microservices for MVP
- **ADR-003**: Use provider-agnostic AI client with Ollama for local dev
- **ADR-004**: Use Flyway for database migrations
- **ADR-005**: Use Next.js App Router for frontend
- **ADR-006**: Use Zustand + SWR for frontend state management
- **ADR-007**: Use single PostgreSQL instance with clear schema boundaries
- **ADR-008**: Use Redis for session, cache, rate limiting, and job queue

(Full ADRs are in `docs/decisions/`)

---

*This architecture document is updated whenever structural changes are made. All changes must be reflected in the relevant ADRs and the change log.*
