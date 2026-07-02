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

```
┌─────────────────────────────────────────────────────────────────────┐
│                        SynapseGraph System                         │
│                                                                     │
│  ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────────┐   │
│  │ Frontend │   │ Backend  │   │AI Service│   │ PostgreSQL   │   │
│  │ (Next.js)│──▶│ (Spring  │──▶│ (Agent)  │   │              │   │
│  │          │   │  Boot)   │   │          │   └──────────────┘   │
│  └──────────┘   └────┬─────┘   └────┬─────┘                      │
│                      │              │     ┌──────────────┐       │
│                      │              │     │    Redis     │       │
│                      ├─────────────▶│────▶│              │       │
│                      │              │     └──────────────┘       │
│                      │              │     ┌──────────────┐       │
│                      │              └────▶│ LLM Provider │       │
│                      │                    │ (Ollama/API) │       │
│                      │                    └──────────────┘       │
│  ┌──────────────┐   │                                       │
│  │   SMTP /     │◀──┘                                       │
│  │ Mail Service │                                            │
│  └──────────────┘                                            │
└─────────────────────────────────────────────────────────────────────┘
         ▲              ▲                 ▲
         │              │                 │
    ┌────┴────┐   ┌────┴────┐      ┌─────┴─────┐
    │Developer│   │ Manager │      │  Admin    │
    │  User   │   │  User   │      │  User     │
    └─────────┘   └─────────┘      └───────────┘

External Integrations: GitHub API, Jira API, Slack API (Phase 2+)
```

### C4 Level 2 — Container Diagram

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              SynapseGraph Platform                          │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐    │
│  │                    Frontend (Next.js 14 / React 18)                 │    │
│  │                                                                     │    │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐           │    │
│  │  │  Auth    │  │ Profile  │  │ Manager  │  │AI Recs   │           │    │
│  │  │  Pages   │  │  Pages   │  │Dashboard │  │  View    │           │    │
│  │  └────┬─────┘  └────┬─────┘  └────┬─────┘  └────┬─────┘           │    │
│  │       └──────────────┴──────────────┴──────────────┘               │    │
│  │                        │ API Client (fetch/SWR)                      │    │
│  └────────────────────────┼────────────────────────────────────────────┘    │
│                           │ HTTPS / JSON                                    │
│  ┌────────────────────────▼────────────────────────────────────────────┐    │
│  │                Backend (Spring Boot 3.3 / Java 21)                  │    │
│  │                                                                     │    │
│  │  ┌─────────────────────────────────────────────────────────┐       │    │
│  │  │                  API Layer (Controllers)                 │       │    │
│  │  │  Auth │ Profile │ Skill │ Task │ Assignment │ Analytics  │       │    │
│  │  └──────────────────────────┬──────────────────────────────┘       │    │
│  │                              │                                      │    │
│  │  ┌──────────────────────────▼──────────────────────────────┐       │    │
│  │  │              Application / Service Layer                 │       │    │
│  │  │  AuthService │ ProfileService │ TaskService │ RecSvc    │       │    │
│  │  └──────────────────────────┬──────────────────────────────┘       │    │
│  │                              │                                      │    │
│  │  ┌──────────────────────────▼──────────────────────────────┐       │    │
│  │  │               Domain / Repository Layer                  │       │    │
│  │  │  JPA Repositories │ Redis Ops │ AI Client │ Email Client │       │    │
│  │  └─────────────────────────────────────────────────────────┘       │    │
│  └─────────────────────────────────────────────────────────────────────┘    │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐    │
│  │                AI Service (Spring Boot / Python FastAPI)            │    │
│  │                                                                     │    │
│  │  ┌──────────┐  ┌──────────────┐  ┌──────────────┐                  │    │
│  │  │ Scoring  │  │ LLM Client  │  │ Explanation  │                  │    │
│  │  │ Engine  │  │ (Pluggable) │  │  Generator   │                  │    │
│  │  └──────────┘  └──────────────┘  └──────────────┘                  │    │
│  └─────────────────────────────────────────────────────────────────────┘    │
│                                                                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐                     │
│  │ PostgreSQL  │  │    Redis     │  │   Ollama     │                     │
│  │   (Data)    │  │  (Cache/Queue)│  │  (LLM local) │                     │
│  └──────────────┘  └──────────────┘  └──────────────┘                     │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Architectural Principles

### 2.1 Clean Architecture (Backend)

The backend follows Clean Architecture with strict layer dependency rules:

```
┌─────────────────────────────────────────────┐
│            Presentation Layer               │
│     (Controllers, DTOs, Validators)         │
│                  │ depends on               │
│  ┌──────────────▼──────────────────────┐   │
│  │         Application Layer           │   │
│  │  (Services, Use Cases, Interfaces)   │   │
│  │                  │ depends on        │   │
│  │  ┌──────────────▼──────────────┐   │   │
│  │  │         Domain Layer          │   │   │
│  │  │  (Entities, Value Objects,    │   │   │
│  │  │   Domain Events, Enums)       │   │   │
│  │  └───────────────────────────────┘   │   │
│  └───────────────────────────────────────┘   │
│                  ▲ implements                │
│  ┌───────────────┴─────────────────────┐   │
│  │       Infrastructure Layer           │   │
│  │  (JPA Repos, Redis, AI Client,       │   │
│  │   Email, Config, Security)           │   │
│  └───────────────────────────────────────┘   │
└─────────────────────────────────────────────┘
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

```
Client Request
    │
    ▼
[JwtAuthenticationFilter] ── validates JWT ──▶ [SecurityContext]
    │
    ▼
[Controller] ── validates input ──▶ [Service]
    │                                     │
    │                              [Repository / AI Client / Redis]
    │                                     │
    │                                     ▼
    │                              [Domain Entity]
    │
    ▼
[ApiResponse<T>] ── serialized to JSON
    │
    ▼
[AuditLogAspect] ── logs mutation ──▶ [Audit Log Table]
    │
    ▼
Client Response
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

```
User submits login form
    │
    ▼
POST /api/v1/auth/login ──▶ tokens (access in response, refresh in httpOnly cookie)
    │
    ▼
Store access token in memory (Zustand)
    │
    ▼
Redirect to dashboard
    │
    ▼
API client attaches Authorization: Bearer <access_token> to all requests
    │
    ▼
On 401 response ──▶ attempt refresh ──▶ POST /api/v1/auth/refresh
    │                                              │
    │                                         success? ── yes ──▶ retry original request
    │                                              │
    │                                         no ──▶ redirect to /login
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

```
┌─────────┐     1. Login (email, password)     ┌──────────────┐
│  Client │ ──────────────────────────────────▶│  Auth        │
│         │                                    │  Controller  │
│         │     2. JWT Access + Refresh Token   │              │
│         │◀────────────────────────────────── │              │
│         │                                    └──────────────┘
│         │
│         │     3. API Request + Bearer Token
│         │──────────────────────────────────▶ ┌──────────────┐
│         │                                    │  JwtAuth     │
│         │                                    │  Filter      │
│         │                                    │  (validates) │
│         │                                    └──────┬───────┘
│         │                                           │
│         │                                    ┌──────▼───────┐
│         │                                    │  Security    │
│         │                                    │  Context     │
│         │                                    └──────┬───────┘
│         │                                           │
│         │     4. API Response                       │
│         │◀────────────────────────────────── ┌──────▼───────┐
│         │                                    │  Controller  │
└─────────┘                                    │  (@PreAuth)  │
                                               └──────────────┘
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

```
┌──────────────────────────────────────────────────┐
│                  Docker Compose                   │
│                                                   │
│  ┌────────┐  ┌────────┐  ┌────────┐  ┌────────┐ │
│  │frontend│  │backend │  │ai-svc  │  │ollama  │ │
│  │ :3000  │  │ :8080  │  │ :8000  │  │ :11434 │ │
│  └────────┘  └───┬────┘  └───┬────┘  └────────┘ │
│                  │           │                    │
│              ┌───┴───────┐                       │
│              │postgresql │     ┌────────┐        │
│              │  :5432    │     │ redis  │        │
│              └───────────┘     │ :6379  │        │
│                                └────────┘        │
└──────────────────────────────────────────────────┘
```

### 8.2 Production (Kubernetes)

```
┌─────────────────────────────────────────────────────────────┐
│                      Kubernetes Cluster                      │
│                                                              │
│  ┌─────────────────────────────────────────────┐            │
│  │              Ingress Controller              │            │
│  │         (TLS termination, routing)          │            │
│  └──────────────┬──────────────┬───────────────┘            │
│                 │              │                             │
│  ┌──────────────▼──┐  ┌───────▼───────┐                    │
│  │  Frontend       │  │  Backend      │                    │
│  │  (Deployment)   │  │  (Deployment) │                    │
│  │  2+ replicas    │  │  2+ replicas  │                    │
│  └────────────────┘  └───────┬───────┘                    │
│                               │                              │
│  ┌────────────────────────────▼──────────┐                 │
│  │           AI Service (Deployment)      │                 │
│  │           1+ replicas (HPA scaled)     │                 │
│  └────────────────────────────────────────┘                 │
│                                                              │
│  ┌─────────────┐  ┌─────────┐  ┌──────────┐  ┌──────────┐  │
│  │ PostgreSQL  │  │  Redis  │  │  Ollama  │  │ SMTP     │  │
│  │ (StatefulSet│  │(Stateful│  │(Deploy + │  │ Relay    │  │
│  │ or managed) │  │ Set/    │  │ GPU node)│  │ (ext)    │  │
│  │             │  │ managed)│  │          │  │          │  │
│  └─────────────┘  └─────────┘  └──────────┘  └──────────┘  │
└─────────────────────────────────────────────────────────────┘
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
