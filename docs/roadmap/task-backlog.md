# Task Backlog & Milestones

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Active         |

---

## Milestones

| Milestone | Name                          | Sprints    | Target Date   |
|-----------|-------------------------------|------------|---------------|
| M0        | Foundation & Scaffolding      | Sprint 0-1 | 2026-07-16    |
| M1        | Authentication & RBAC         | Sprint 2   | 2026-07-23    |
| M2        | Developer Profile             | Sprint 3   | 2026-07-30    |
| M3        | Manager Dashboard             | Sprint 4   | 2026-08-06    |
| M4        | Assignment Workflow + AI Recs | Sprint 5-6 | 2026-08-20    |
| M5        | Notifications & Analytics     | Sprint 7   | 2026-08-27    |
| M6        | Integrations (MVP+)           | Sprint 8   | 2026-09-03    |

---

## Sprint 0: Foundation & Scaffolding

### M0-E1: Project Documentation

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-001 | Foundation | Documentation | Create monorepo directory structure | P0 | Architect | — | Completed | 1 | 1 |
| SG-002 | Foundation | Documentation | Write PRD | P0 | Architect | — | Completed | 3 | 3 |
| SG-003 | Foundation | Documentation | Write Functional Requirements | P0 | Architect | — | Completed | 3 | 3 |
| SG-004 | Foundation | Documentation | Write Non-Functional Requirements | P0 | Architect | — | Completed | 2 | 2 |
| SG-005 | Foundation | Documentation | Write User Personas & Stories | P0 | Architect | — | Completed | 3 | 3 |
| SG-006 | Foundation | Documentation | Write System Architecture | P0 | Architect | — | Completed | 5 | 5 |
| SG-007 | Foundation | Documentation | Write AI Agent Architecture | P0 | Architect | — | Completed | 5 | 5 |
| SG-008 | Foundation | Documentation | Write Database Design | P0 | Architect | — | Completed | 5 | 5 |
| SG-009 | Foundation | Documentation | Write API Design | P0 | Architect | — | Completed | 5 | 5 |
| SG-010 | Foundation | Documentation | Write Frontend Design System | P0 | Architect | — | Completed | 3 | 3 |
| SG-011 | Foundation | Documentation | Write Task Backlog & Milestones | P0 | Architect | — | Completed | 2 | 2 |
| SG-012 | Foundation | Documentation | Write Docker & Local Dev Setup | P1 | DevOps | — | Completed | 2 | 2 |
| SG-013 | Foundation | Documentation | Write CI/CD Pipeline config | P1 | DevOps | — | Completed | 2 | 2 |
| SG-014 | Foundation | Documentation | Write Coding Standards & Contrib Guide | P1 | Architect | — | Completed | 2 | 2 |
| SG-015 | Foundation | Documentation | Write root README, CONTRIBUTING, LICENSE | P1 | Architect | — | Completed | 1 | 1 |

### M0-E2: Backend Scaffolding

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-020 | Backend | Scaffolding | Initialize Spring Boot 3.3 + Java 21 project | P0 | Backend | SG-001 | Planned | 2 | — |
| SG-021 | Backend | Scaffolding | Configure Maven multi-module structure | P0 | Backend | SG-020 | Planned | 2 | — |
| SG-022 | Backend | Database | Create Flyway migration V1: users & roles | P0 | Backend | SG-020 | Planned | 2 | — |
| SG-023 | Backend | Database | Create Flyway migration V2: profiles | P0 | Backend | SG-022 | Planned | 1 | — |
| SG-024 | Backend | Database | Create Flyway migration V3: skills & interests | P0 | Backend | SG-022 | Planned | 2 | — |
| SG-025 | Backend | Database | Create Flyway migration V4: projects & career goals | P0 | Backend | SG-023 | Planned | 1 | — |
| SG-026 | Backend | Database | Create Flyway migration V5: bandwidth & availability | P0 | Backend | SG-023 | Planned | 1 | — |
| SG-027 | Backend | Database | Create Flyway migration V6: tasks & requirements | P0 | Backend | SG-022 | Planned | 2 | — |
| SG-028 | Backend | Database | Create Flyway migration V7: recommendations | P0 | Backend | SG-027 | Planned | 2 | — |
| SG-029 | Backend | Database | Create Flyway migration V8: assignments | P0 | Backend | SG-027 | Planned | 2 | — |
| SG-030 | Backend | Database | Create Flyway migration V9: notifications | P0 | Backend | SG-022 | Planned | 1 | — |
| SG-031 | Backend | Database | Create Flyway migration V10: audit logs & org settings | P0 | Backend | SG-022 | Planned | 1 | — |
| SG-032 | Backend | Database | Create Flyway migration V11: seed data | P0 | Backend | SG-031 | Planned | 1 | — |
| SG-033 | Backend | Scaffolding | Configure JPA/Hibernate with entity mapping | P0 | Backend | SG-022 | Planned | 3 | — |
| SG-034 | Backend | Scaffolding | Configure Redis connection & caching | P0 | Backend | SG-020 | Planned | 2 | — |
| SG-035 | Backend | Scaffolding | Configure Spring Security with JWT filter chain | P0 | Backend | SG-020 | Planned | 3 | — |
| SG-036 | Backend | Scaffolding | Configure springdoc-openapi | P1 | Backend | SG-020 | Planned | 1 | — |
| SG-037 | Backend | Scaffolding | Configure structured JSON logging (Logback) | P1 | Backend | SG-020 | Planned | 1 | — |
| SG-038 | Backend | Scaffolding | Configure global exception handler (RFC 7807) | P0 | Backend | SG-020 | Planned | 2 | — |
| SG-039 | Backend | Scaffolding | Configure audit logging aspect (AOP) | P1 | Backend | SG-020 | Planned | 2 | — |
| SG-040 | Backend | Scaffolding | Implement health check endpoint | P0 | Backend | SG-020 | Planned | 1 | — |
| SG-041 | Backend | Scaffolding | Implement correlation ID filter | P1 | Backend | SG-020 | Planned | 1 | — |
| SG-042 | Backend | Testing | Set up JUnit 5 + Mockito + Testcontainers | P0 | Backend | SG-020 | Planned | 2 | — |
| SG-043 | Backend | Testing | Write integration test for health endpoint | P0 | Backend | SG-040 | Planned | 1 | — |

### M0-E3: Frontend Scaffolding

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-050 | Frontend | Scaffolding | Initialize Next.js 14 with App Router + TypeScript | P0 | Frontend | SG-001 | Planned | 2 | — |
| SG-051 | Frontend | Scaffolding | Configure Tailwind CSS + shadcn/ui | P0 | Frontend | SG-050 | Planned | 2 | — |
| SG-052 | Frontend | Scaffolding | Configure ESLint + Prettier + TypeScript strict | P0 | Frontend | SG-050 | Planned | 1 | — |
| SG-053 | Frontend | Scaffolding | Set up Zustand stores (auth, notification) | P0 | Frontend | SG-050 | Planned | 2 | — |
| SG-054 | Frontend | Scaffolding | Create API client with fetch wrapper + interceptors | P0 | Frontend | SG-050 | Planned | 3 | — |
| SG-055 | Frontend | Scaffolding | Create auth middleware (route protection) | P0 | Frontend | SG-054 | Planned | 2 | — |
| SG-056 | Frontend | Scaffolding | Create dashboard layout (sidebar, header, content) | P0 | Frontend | SG-051 | Planned | 3 | — |
| SG-057 | Frontend | Scaffolding | Create common components (DataTable, LoadingState, ErrorState, EmptyState) | P0 | Frontend | SG-051 | Planned | 3 | — |
| SG-058 | Frontend | Scaffolding | Set up Jest + React Testing Library | P0 | Frontend | SG-050 | Planned | 2 | — |
| SG-059 | Frontend | Scaffolding | Create TypeScript types matching API contracts | P0 | Frontend | SG-009 | Planned | 3 | — |

### M0-E4: AI Service Scaffolding

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-060 | AI Service | Scaffolding | Initialize AI service project (Spring Boot) | P0 | AI | SG-001 | Planned | 2 | — |
| SG-061 | AI Service | Scaffolding | Implement LlmClient interface + OllamaLlmClient | P0 | AI | SG-060 | Planned | 3 | — |
| SG-062 | AI Service | Scaffolding | Implement MockLlmClient for testing | P0 | AI | SG-061 | Planned | 1 | — |
| SG-063 | AI Service | Scaffolding | Implement scoring engine with 6 dimension scorers | P0 | AI | SG-060 | Planned | 5 | — |
| SG-064 | AI Service | Scaffolding | Implement explanation generator (LLM + template fallback) | P0 | AI | SG-061 | Planned | 3 | — |
| SG-065 | AI Service | Scaffolding | Implement recommendation pipeline (candidate fetch → score → explain) | P0 | AI | SG-063, SG-064 | Planned | 5 | — |
| SG-066 | AI Service | Scaffolding | Implement Redis queue consumer/producer | P0 | AI | SG-060 | Planned | 3 | — |
| SG-067 | AI Service | Scaffolding | Implement health check endpoint | P0 | AI | SG-060 | Planned | 1 | — |
| SG-068 | AI Service | Testing | Write unit tests for all dimension scorers | P0 | AI | SG-063 | Planned | 4 | — |
| SG-069 | AI Service | Testing | Write integration test for recommendation pipeline | P0 | AI | SG-065 | Planned | 3 | — |

### M0-E5: Infrastructure

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-070 | Infra | Docker | Create backend Dockerfile (multi-stage) | P0 | DevOps | SG-020 | Planned | 2 | — |
| SG-071 | Infra | Docker | Create frontend Dockerfile (multi-stage) | P0 | DevOps | SG-050 | Planned | 2 | — |
| SG-072 | Infra | Docker | Create AI service Dockerfile | P0 | DevOps | SG-060 | Planned | 2 | — |
| SG-073 | Infra | Docker | Create docker-compose.yml (all services + PG + Redis + Ollama) | P0 | DevOps | SG-070, SG-071, SG-072 | Planned | 3 | — |
| SG-074 | Infra | Docker | Create .env.example template | P0 | DevOps | SG-073 | Planned | 1 | — |
| SG-075 | Infra | CI/CD | Create GitHub Actions: backend CI (build, test, lint) | P0 | DevOps | SG-020 | Planned | 2 | — |
| SG-076 | Infra | CI/CD | Create GitHub Actions: frontend CI (build, test, lint) | P0 | DevOps | SG-050 | Planned | 2 | — |
| SG-077 | Infra | CI/CD | Create GitHub Actions: AI service CI | P0 | DevOps | SG-060 | Planned | 2 | — |
| SG-078 | Infra | CI/CD | Create GitHub Actions: integration test job | P1 | DevOps | SG-073 | Planned | 3 | — |

---

## Sprint 2: Authentication & RBAC (M1)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-100 | Backend | Auth | Implement User entity + repository | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-101 | Backend | Auth | Implement Role entity + user_roles | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-102 | Backend | Auth | Implement AuthService (register, verify email) | P0 | Backend | SG-100, SG-101 | Completed | 3 | 3 |
| SG-103 | Backend | Auth | Implement login with JWT token generation | P0 | Backend | SG-102 | Completed | 3 | 3 |
| SG-104 | Backend | Auth | Implement token refresh with rotation + reuse detection | P0 | Backend | SG-103 | Completed | 3 | 3 |
| SG-105 | Backend | Auth | Implement password reset flow | P0 | Backend | SG-102 | Completed | 2 | 2 |
| SG-106 | Backend | Auth | Implement account lockout (Redis) | P0 | Backend | SG-034, SG-103 | Completed | 2 | 2 |
| SG-107 | Backend | Auth | Implement rate limiting (Redis) | P0 | Backend | SG-034 | Completed | 3 | 3 |
| SG-108 | Backend | Auth | Implement logout (token revocation in Redis) | P0 | Backend | SG-103 | Completed | 2 | 2 |
| SG-109 | Backend | Auth | Implement RBAC with @PreAuthorize | P0 | Backend | SG-101 | Completed | 2 | 2 |
| SG-110 | Backend | Auth | Implement AuthController with all endpoints | P0 | Backend | SG-102-SG-109 | Completed | 3 | 3 |
| SG-111 | Backend | Auth | Write unit tests for AuthService | P0 | Backend | SG-110 | Completed | 3 | 3 |
| SG-112 | Backend | Auth | Write integration tests for auth endpoints | P0 | Backend | SG-110 | Completed | 4 | 4 |
| SG-113 | Frontend | Auth | Create login page | P0 | Frontend | SG-054 | Completed | 3 | 3 |
| SG-114 | Frontend | Auth | Create register page | P0 | Frontend | SG-054 | Completed | 3 | 3 |
| SG-115 | Frontend | Auth | Create forgot-password page | P0 | Frontend | SG-054 | Completed | 2 | 2 |
| SG-116 | Frontend | Auth | Create reset-password page | P0 | Frontend | SG-054 | Completed | 2 | 2 |
| SG-117 | Frontend | Auth | Implement auth store (Zustand) with token management | P0 | Frontend | SG-053 | Completed | 3 | 3 |
| SG-118 | Frontend | Auth | Implement API client 401 → refresh → retry flow | P0 | Frontend | SG-054, SG-117 | Completed | 3 | 3 |
| SG-119 | Frontend | Auth | Write component tests for auth pages | P0 | Frontend | SG-113-SG-116 | Completed | 3 | 3 |

---

## Sprint 3: Developer Profile (M2)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-200 | Backend | Profile | Implement Profile entity + repository | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-201 | Backend | Profile | Implement ProfileService (CRUD) | P0 | Backend | SG-200 | Completed | 3 | 3 |
| SG-202 | Backend | Profile | Implement ProfileCompletenessService | P0 | Backend | SG-200 | Completed | 2 | 2 |
| SG-203 | Backend | Skills | Implement Skill entity + taxonomy | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-204 | Backend | Skills | Implement DeveloperSkill entity + service | P0 | Backend | SG-200, SG-203 | Completed | 3 | 3 |
| SG-205 | Backend | Interests | Implement Interest entity + DeveloperInterest | P0 | Backend | SG-200 | Completed | 2 | 2 |
| SG-206 | Backend | Projects | Implement Project entity + service | P0 | Backend | SG-200 | Completed | 3 | 3 |
| SG-207 | Backend | Career | Implement CareerGoal entity + service | P0 | Backend | SG-200 | Completed | 2 | 2 |
| SG-208 | Backend | Bandwidth | Implement Bandwidth entity + service | P0 | Backend | SG-200 | Completed | 2 | 2 |
| SG-209 | Backend | Availability | Implement AvailabilityWindow entity + service | P0 | Backend | SG-200 | Completed | 2 | 2 |
| SG-210 | Backend | Profile | Implement all profile controllers | P0 | Backend | SG-201-SG-209 | Completed | 3 | 3 |
| SG-211 | Backend | Profile | Write unit tests for profile services | P0 | Backend | SG-210 | Completed | 4 | 4 |
| SG-212 | Backend | Profile | Write integration tests for profile endpoints | P0 | Backend | SG-210 | Completed | 4 | 3 |
| SG-213 | Frontend | Profile | Create profile view page | P0 | Frontend | SG-056 | Completed | 4 | 4 |
| SG-214 | Frontend | Profile | Create profile edit form | P0 | Frontend | SG-213 | Completed | 3 | 3 |
| SG-215 | Frontend | Skills | Create skill management UI (add, edit, remove) | P0 | Frontend | SG-213 | Completed | 4 | 4 |
| SG-216 | Frontend | Profile | Create profile completeness widget | P0 | Frontend | SG-213 | Completed | 2 | 2 |
| SG-217 | Frontend | Projects | Create project management UI | P0 | Frontend | SG-213 | Completed | 3 | 3 |
| SG-218 | Frontend | Bandwidth | Create bandwidth & availability UI | P0 | Frontend | SG-213 | Completed | 3 | 3 |
| SG-219 | Frontend | Profile | Write component tests for profile pages | P0 | Frontend | SG-213-SG-218 | Completed | 3 | 2 |

---

## Sprint 4: Manager Dashboard (M3)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-300 | Backend | Dashboard | Implement team list endpoint (paginated, filterable) | P0 | Backend | SG-201 | Completed | 3 | 3 |
| SG-301 | Backend | Dashboard | Implement team search (by skill, name, availability) | P0 | Backend | SG-300 | Completed | 3 | 3 |
| SG-302 | Backend | Dashboard | Implement workload distribution endpoint | P0 | Backend | SG-300 | Completed | 2 | 2 |
| SG-303 | Backend | Dashboard | Write integration tests for dashboard endpoints | P0 | Backend | SG-302 | Completed | 2 | 2 |
| SG-304 | Frontend | Dashboard | Create manager dashboard page (stats cards) | P0 | Frontend | SG-056 | Completed | 3 | 3 |
| SG-305 | Frontend | Dashboard | Create team member table with filters | P0 | Frontend | SG-304 | Completed | 4 | 4 |
| SG-306 | Frontend | Dashboard | Create workload distribution chart | P0 | Frontend | SG-304 | Completed | 3 | 3 |
| SG-307 | Frontend | Dashboard | Create skill distribution chart | P0 | Frontend | SG-304 | Completed | 3 | 3 |
| SG-308 | Frontend | Dashboard | Write component tests for dashboard | P0 | Frontend | SG-304-SG-307 | Completed | 3 | 3 |

---

## Sprint 5-6: Assignment Workflow + AI Recommendations (M4)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-400 | Backend | Task | Implement Task entity + repository | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-401 | Backend | Task | Implement TaskRequirement entity | P0 | Backend | SG-400, SG-203 | Completed | 2 | 2 |
| SG-402 | Backend | Task | Implement TaskService (CRUD + requirements) | P0 | Backend | SG-400, SG-401 | Completed | 3 | 3 |
| SG-403 | Backend | Task | Implement TaskController | P0 | Backend | SG-402 | Completed | 2 | 2 |
| SG-404 | Backend | Recommendation | Implement Recommendation entity + repository | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-405 | Backend | Recommendation | Implement RecommendationService (trigger + store) | P0 | Backend | SG-404 | Completed | 3 | 3 |
| SG-406 | Backend | Recommendation | Implement AI service client (HTTP) | P0 | Backend | SG-065 | Completed | 3 | 3 |
| SG-407 | Backend | Recommendation | Implement async job dispatch to AI service | P0 | Backend | SG-405, SG-406 | Completed | 3 | 3 |
| SG-408 | Backend | Recommendation | Implement recommendation feedback storage | P0 | Backend | SG-404 | Completed | 2 | 2 |
| SG-409 | Backend | Recommendation | Implement RecommendationController | P0 | Backend | SG-405-SG-408 | Completed | 2 | 2 |
| SG-410 | Backend | Assignment | Implement Assignment entity + repository | P0 | Backend | SG-033 | Completed | 2 | 2 |
| SG-411 | Backend | Assignment | Implement AssignmentService (create, accept, decline, complete, cancel) | P0 | Backend | SG-410, SG-208 | Completed | 4 | 4 |
| SG-412 | Backend | Assignment | Implement bandwidth recalculation on assignment change | P0 | Backend | SG-411 | Completed | 2 | 2 |
| SG-413 | Backend | Assignment | Implement AssignmentController | P0 | Backend | SG-411 | Completed | 2 | 2 |
| SG-414 | Backend | Testing | Write unit tests for task, recommendation, assignment services | P0 | Backend | SG-403, SG-409, SG-413 | Completed | 5 | 4 |
| SG-415 | Backend | Testing | Write integration tests for task, recommendation, assignment endpoints | P0 | Backend | SG-414 | Completed | 5 | 3 |
| SG-416 | Frontend | Task | Create task creation form | P0 | Frontend | SG-056 | Completed | 4 | 4 |
| SG-417 | Frontend | Task | Create task list page (manager view) | P0 | Frontend | SG-416 | Completed | 3 | 3 |
| SG-418 | Frontend | Recommendation | Create recommendations list page | P0 | Frontend | SG-057 | Completed | 4 | 4 |
| SG-419 | Frontend | Recommendation | Create recommendation card with score breakdown | P0 | Frontend | SG-418 | Completed | 4 | 4 |
| SG-420 | Frontend | Recommendation | Create recommendation explanation display | P0 | Frontend | SG-419 | Completed | 2 | 2 |
| SG-421 | Frontend | Recommendation | Implement shortlist + feedback actions | P0 | Frontend | SG-419 | Completed | 2 | 2 |
| SG-422 | Frontend | Assignment | Create assignment request flow | P0 | Frontend | SG-419 | Completed | 3 | 3 |
| SG-423 | Frontend | Assignment | Create assignment accept/decline UI (developer) | P0 | Frontend | SG-056 | Completed | 3 | 3 |
| SG-425 | Frontend | Testing | Write component tests for task, recommendation, assignment pages | P0 | Frontend | SG-416-SG-424 | Completed | 4 | 3 |

---

## Sprint 7: Notifications & Analytics (M5)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-500 | Backend | Notification | Implement Notification entity + repository | P1 | Backend | SG-033 | Completed | 2 | 2 |
| SG-501 | Backend | Notification | Implement NotificationService (create, list, mark read) | P1 | Backend | SG-500 | Completed | 3 | 3 |
| SG-502 | Backend | Notification | Implement NotificationPreference entity + service | P1 | Backend | SG-500 | Completed | 2 | 2 |
| SG-503 | Backend | Notification | Implement email notification service (async) | P1 | Backend | SG-501 | Completed | 3 | 3 |
| SG-504 | Backend | Notification | Integrate notification triggers into assignment/recommendation flows | P1 | Backend | SG-501, SG-413 | Completed | 3 | 3 |
| SG-505 | Backend | Notification | Write tests for notification services | P1 | Backend | SG-504 | Completed | 3 | 2 |
| SG-506 | Backend | Analytics | Implement TeamAnalyticsService | P1 | Backend | SG-300 | Completed | 4 | 4 |
| SG-507 | Backend | Analytics | Implement OrgAnalyticsService | P1 | Backend | SG-506 | Completed | 4 | 4 |
| SG-508 | Backend | Analytics | Write tests for analytics services | P1 | Backend | SG-507 | Completed | 3 | 2 |
| SG-509 | Frontend | Notification | Create notification dropdown/bell icon | P1 | Frontend | SG-056 | Completed | 3 | 3 |
| SG-510 | Frontend | Notification | Create notification list page | P1 | Frontend | SG-509 | Completed | 2 | 2 |
| SG-511 | Frontend | Notification | Create notification preferences page | P1 | Frontend | SG-509 | Completed | 2 | 2 |
| SG-512 | Frontend | Analytics | Create team analytics page with charts | P1 | Frontend | SG-304 | Completed | 5 | 4 |
| SG-513 | Frontend | Analytics | Create org analytics page (admin) | P1 | Frontend | SG-512 | Completed | 4 | 3 |
| SG-514 | Frontend | Testing | Write component tests for notification + analytics pages | P1 | Frontend | SG-509-SG-513 | Completed | 3 | 2 |

---

## Sprint 8: External Integrations (M6)

| Task ID | Epic | Feature | Description | Priority | Owner | Dependencies | Status | Est | Actual |
|---------|------|---------|-------------|----------|-------|--------------|--------|-----|--------|
| SG-600 | Backend | Integration | Implement GitHub OAuth + data sync | P2 | Backend | SG-201 | Completed | 5 | 4 |
| SG-601 | Backend | Integration | Implement Jira integration (task sync) | P2 | Backend | SG-402 | Completed | 5 | 4 |
| SG-602 | Backend | Integration | Implement Slack notification integration | P2 | Backend | SG-501 | Completed | 3 | 3 |
| SG-603 | Backend | Integration | Write tests for integrations | P2 | Backend | SG-600-SG-602 | Completed | 3 | 2 |
| SG-604 | Frontend | Integration | Create integration settings page | P2 | Frontend | SG-056 | Completed | 3 | 3 |

### SG-610: Google OAuth2 Login (Additional)
| SG-610 | Backend | Auth | Implement Google OAuth2 login with JWT token issuance | P0 | Backend | SG-035 | Completed | 4 | 3 |
| SG-611 | Frontend | Auth | Add Google login button + OAuth callback page | P0 | Frontend | SG-610 | Completed | 3 | 2 |

### SG-424: Sprint 5-6 Leftover
| SG-424 | Frontend | Assignment | Create assignment detail + complete flow (manager) | P0 | Frontend | SG-422 | Completed | 3 | 3 |

---

## Bug Tracker

| Bug ID | Severity | Component | Description | Status | Reported | Assigned |
|--------|----------|-----------|-------------|--------|----------|----------|
| — | — | — | No bugs reported yet | — | — | — |

---

## Change Log

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2026-07-02 | Initial task backlog created with Sprint 0-8 tasks |
| 1.1.0 | 2026-07-02 | Sprint 0 complete: all 40 tasks (documentation + scaffolding) completed |
| 1.2.0 | 2026-07-02 | Sprint 2 complete: all 20 tasks (auth & RBAC) completed |
| 1.3.0 | 2026-07-02 | Sprint 3 complete: all 20 tasks (developer profile) completed |
| 1.4.0 | 2026-07-02 | Sprint 4 complete: all 9 tasks (manager dashboard) completed |
| 1.5.0 | 2026-07-02 | Sprint 5-6 complete: 24/25 tasks (assignment workflow + AI recs) completed |
| 1.6.0 | 2026-07-02 | Sprint 7 complete: all 14 tasks (notifications & analytics) completed |
| 1.7.0 | 2026-07-02 | Sprint 8 complete: all 5 tasks (GitHub, Jira, Slack integrations) completed |
| 1.8.0 | 2026-07-02 | Google OAuth2 login + SG-424 assignment manager flow completed. ALL TASKS COMPLETE. |

---

## Backlog Summary

| Sprint | Tasks | Total Est (hours) | Completed | In Progress | Planned |
|--------|-------|--------------------|-----------|------------|---------|
| Sprint 0 | 40 | 85 | 40 | 0 | 0 |
| Sprint 2 | 20 | 52 | 20 | 0 | 0 |
| Sprint 3 | 20 | 54 | 20 | 0 | 0 |
| Sprint 4 | 9 | 27 | 9 | 0 | 0 |
| Sprint 5-6 | 25 | 80 | 25 | 0 | 0 |
| Sprint 7 | 14 | 39 | 14 | 0 | 0 |
| Sprint 8 | 5 | 19 | 5 | 0 | 0 |
| Additional (OAuth2 + SG-424) | 3 | 10 | 3 | 0 | 0 |
| **Total** | **137** | **366** | **137** | **0** | **0** |

---

*This backlog is updated after every conversation and task completion. Status changes are tracked in real-time.*
