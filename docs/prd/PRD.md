# Product Requirements Document (PRD)

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field            | Value                                              |
|------------------|----------------------------------------------------|
| Document Owner   | Chief Architect                                    |
| Status           | Draft                                              |
| Version          | 1.0.0                                              |
| Last Updated      | 2026-07-02                                         |
| Target Release   | MVP — Sprint 5 / v1.0.0                            |

---

## 1. Executive Summary

SynapseGraph is a production-grade SaaS platform that closes the communication gap between engineering managers and developers. It uses an AI-powered recommendation engine to match the right engineer to the right task based on a multidimensional profile: skills, interests, past projects, current bandwidth, availability, and career goals. Developers maintain rich professional profiles while the AI proactively surfaces opportunities aligned with their aspirations. Managers gain data-driven visibility into team capabilities, reducing guesswork in staffing decisions and improving both project outcomes and developer satisfaction.

---

## 2. Problem Statement

### 2.1 The Gap

Engineering managers struggle to answer a deceptively simple question: *"Who is the best person for this task?"* The information needed to answer it is fragmented across:

- Spreadsheets and ad-hoc skill matrices (always outdated)
- Slack messages and email threads
- HRIS systems (capture titles, not actual capability)
- Git history (visible to few, understood by fewer)
- Individual memory (lost on attrition)

Developers, in turn, lack visibility into upcoming opportunities that match their growth goals. They are assigned to work that may not align with their interests, leading to disengagement and attrition.

### 2.2 Cost of the Problem

| Impact Area              | Cost                                                            |
|--------------------------|-----------------------------------------------------------------|
| Misallocated talent      | Projects staffed with wrong skill match → delays, rework       |
| Developer dissatisfaction| No visibility into growth opportunities → disengagement         |
| Onboarding friction      | New managers spend weeks learning team capabilities             |
| Knowledge silos          | Critical expertise concentrated in few people, undocumented    |
| Attrition                | Developers leave when they feel unseen and misassigned          |

---

## 3. Product Vision

> **Vision**: Become the central nervous system for engineering talent intelligence — where managers discover the right engineer instantly, developers are proactively matched to growth opportunities, and every assignment decision is backed by data.

> **Mission**: Eliminate guesswork from engineering staffing by combining rich developer profiles with AI-driven recommendations that respect both business needs and individual career aspirations.

---

## 4. Target Users

### 4.1 Primary Personas

| Persona              | Role                          | Key Need                                           |
|----------------------|-------------------------------|----------------------------------------------------|
| **Engineering Manager** | Staffs teams, assigns work | Find best-fit engineer for a task quickly and fairly|
| **Developer**        | Does the engineering work     | Maintain profile; get matched to interesting work  |
| **Platform Admin**   | Manages the platform         | Manage users, roles, org settings, audit logs      |

### 4.2 Secondary Personas

| Persona              | Role                          | Key Need                                           |
|----------------------|-------------------------------|----------------------------------------------------|
| **VP of Engineering**| Oversees multiple teams      | Org-level talent visibility and analytics          |
| **Tech Lead**        | Influences assignment decisions| Validate technical fit of recommended engineers   |
| **HR / People Ops**  | Supports talent development   | Understand skill distribution, identify gaps       |

(Detailed personas and user stories are in `docs/prd/personas-and-stories.md`.)

---

## 5. Goals and Success Metrics

### 5.1 Product Goals

| # | Goal                                                              | Success Metric                                        | Target (MVP)        |
|---|-------------------------------------------------------------------|-------------------------------------------------------|---------------------|
| G1| Managers can find best-fit engineers for any task                 | Time-to-shortlist per task                            | < 5 minutes         |
| G2| Developers maintain up-to-date profiles                           | Profile completeness score (avg per developer)        | > 80%               |
| G3| AI recommendations are trusted and adopted                        | Manager acceptance rate of top-3 recommendations       | > 60%               |
| G4| Developers receive relevant opportunity matches                   | Developer opt-in rate to recommended opportunities     | > 40%               |
| G5| Platform reduces misallocation                                    | Post-assignment satisfaction survey score             | > 4.0 / 5.0         |

### 5.2 Business Goals

| # | Goal                                        | Metric                                        | Target              |
|---|---------------------------------------------|-----------------------------------------------|---------------------|
| B1| Achieve product-market fit in target orgs  | Number of active organizations               | 5 trial orgs        |
| B2| Sustain developer engagement               | Monthly Active Users (MAU) / registered       | > 70%               |
| B3| Convert trial to paid                      | Trial-to-paid conversion rate                  | > 30%               |

---

## 6. Scope

### 6.1 In Scope (MVP)

| Feature Area                      | Description                                                         | Priority |
|-----------------------------------|---------------------------------------------------------------------|----------|
| Authentication & RBAC             | JWT auth, roles (Developer, Manager, Admin), password reset, email verification | P0       |
| Developer Profile                 | Bio, skills, interests, career goals, experience, availability     | P0       |
| Skills & Interests Management     | CRUD for skills, self-assessment levels, interests taxonomy        | P0       |
| Projects & Experience             | Project history, contributions, role, outcomes                      | P0       |
| Bandwidth & Availability           | Current allocation %, availability windows, PTO calendar            | P0       |
| Manager Dashboard                 | Team overview, search/filter, talent grid, workload distribution    | P0       |
| Assignment Workflow               | Create task → AI recommends → manager selects → developer accepts/declines | P0   |
| AI Recommendation Engine          | Multidimensional scoring, ranking, explanation, confidence score    | P0       |
| Notifications                     | In-app + email notifications for assignments, recommendations, status changes | P1   |
| Analytics & Reporting              | Skill distribution, utilization, recommendation effectiveness, team gaps | P1   |
| External Integrations             | GitHub (commit/repo insights), Jira (task sync), Slack (notifications) | P2   |

### 6.2 Out of Scope (MVP)

| Excluded Feature                  | Reason                                                        |
|-----------------------------------|---------------------------------------------------------------|
| Mobile native apps                | Responsive web is sufficient for MVP                          |
| Vector search / semantic matching | Implement in Phase 2 once embedding pipeline is ready        |
| Multi-tenant org hierarchy        | MVP supports single org; multi-org in Phase 2                 |
| Calendar deep-link (Google/Outlook)| Manual availability input for MVP; calendar sync in Phase 2  |
| Real-time collaborative editing   | Single-editor profiles for MVP                                |
| Marketplace for opportunities     | Internal org use only for MVP                                 |

---

## 7. Core Workflows

### 7.1 Manager Assignment Workflow

```mermaid
flowchart TD
    A[Manager creates a task with required skills, complexity, timeline] --> B[AI Recommendation Engine scores all matching developers]
    B --> C[Manager reviews ranked recommendations with explanations]
    C --> D[Manager selects a developer → sends assignment request]
    D --> E[Developer receives notification → accepts / declines / negotiates]
    E --> F[Assignment confirmed → task tracker updated → workload recalculated]
    F --> G[Analytics updated → recommendation feedback loop]
```

### 7.2 Developer Profile Maintenance Workflow

```mermaid
flowchart TD
    A[Developer logs in → sees profile completeness score] --> B[System surfaces suggested updates - skill gaps, missing projects]
    B --> C[Developer updates skills, interests, career goals, availability]
    C --> D[AI recalculates match score → new opportunities surfaced]
    D --> E[Developer receives notification for new matching opportunities]
```

### 7.3 AI Recommendation Workflow

```mermaid
flowchart TD
    A[Task requirements extracted<br/>skills, domain, complexity, timeline] --> B[Candidate pool generated<br/>available developers with matching base skills]
    B --> C[Multidimensional scoring]
    C --> C1[Skill match score<br/>weighted by proficiency level]
    C --> C2[Interest alignment score]
    C --> C3[Experience relevance score<br/>project similarity]
    C --> C4[Bandwidth availability score]
    C --> C5[Career goal alignment score]
    C --> C6[Historical performance score<br/>from past assignments]
    C1 & C2 & C3 & C4 & C5 & C6 --> D[Composite score calculated with configurable weights]
    D --> E[Top-N recommendations with explanation and confidence]
    E --> F[Manager feedback captured → model refinement loop]
```

---

## 8. Functional Requirements Summary

(Detailed in `docs/prd/functional-requirements.md`)

| FR ID  | Area                | Requirement                                            | Priority |
|--------|---------------------|--------------------------------------------------------|----------|
| FR-001 | Authentication      | Users can register and log in with email/password      | P0       |
| FR-002 | Authentication      | System supports role-based access control               | P0       |
| FR-010 | Profile             | Developer can create and update professional profile    | P0       |
| FR-020 | Skills              | Developer can add skills with self-assessed proficiency | P0       |
| FR-030 | Availability        | Developer can set current bandwidth and availability    | P0       |
| FR-040 | Task                | Manager can create a task with requirements             | P0       |
| FR-050 | Recommendation      | AI generates ranked developer recommendations for tasks | P0       |
| FR-060 | Assignment          | Manager can assign a task to a developer                | P0       |
| FR-070 | Assignment          | Developer can accept or decline an assignment           | P0       |
| FR-080 | Notification        | System sends notifications for key events               | P1       |
| FR-090 | Analytics           | Manager can view team analytics and reports             | P1       |
| FR-100 | Integration         | System integrates with GitHub, Jira, Slack              | P2       |

---

## 9. Non-Functional Requirements Summary

(Detailed in `docs/prd/non-functional-requirements.md`)

| NFR ID | Category      | Requirement                                             | Target                  |
|--------|---------------|---------------------------------------------------------|-------------------------|
| NFR-01 | Performance   | API response time for standard CRUD operations          | < 200ms (p95)           |
| NFR-02 | Performance   | AI recommendation generation time                      | < 5 seconds             |
| NFR-03 | Scalability   | Support up to concurrent users per organization         | 500                     |
| NFR-04 | Availability  | Platform uptime                                         | 99.5% (MVP)             |
| NFR-05 | Security      | All data encrypted in transit (TLS 1.2+)               | Enforced                |
| NFR-06 | Security      | Passwords hashed with bcrypt (cost ≥ 12)                | Enforced                |
| NFR-07 | Security      | JWT tokens with short expiry + refresh token rotation   | 15min access / 7d refresh|
| NFR-08 | Auditability  | All mutation actions logged with actor, timestamp, diff | Enforced                |
| NFR-09 | Maintainability| Test coverage for backend services                     | > 80%                   |
| NFR-10 | Maintainability| All APIs documented via OpenAPI 3.0                     | Enforced                |

---

## 10. Key Assumptions

1. Organizations using SynapseGraph have between 10 and 500 engineers.
2. A single organization operates a single SynapseGraph instance in MVP.
3. Developers are willing to self-report skills, interests, and availability.
4. Managers are willing to provide feedback on AI recommendations.
5. The LLM provider is available and accessible (Ollama locally, cloud API in production).
6. Integration targets (GitHub, Jira, Slack) provide stable APIs.

---

## 11. Constraints

| Constraint              | Detail                                                        |
|-------------------------|---------------------------------------------------------------|
| Technology stack        | Frontend: Next.js, React, TypeScript, Tailwind, shadcn/ui     |
|                         | Backend: Spring Boot, Java 21, PostgreSQL, Redis, JPA/Hibernate |
|                         | AI: Provider-agnostic (Ollama local, OpenAI/Anthropic in prod)|
|                         | Infra: Docker, Docker Compose, Kubernetes, GitHub Actions     |
| Auth                    | Spring Security + JWT (swappable to Keycloak/OIDC later)      |
| Deployment              | Containerized; must run locally via Docker Compose            |
| Budget                  | Open-source tooling for local dev; cloud API costs monitored  |

---

## 12. Risks and Mitigations

| Risk                                        | Likelihood | Impact | Mitigation                                                       |
|---------------------------------------------|-----------|--------|-------------------------------------------------------------------|
| AI recommendations low quality              | Medium    | High   | Multidimensional scoring + human feedback loop + continuous tuning|
| Developers don't maintain profiles           | High      | High   | Profile completeness score, gamification, AI-suggested updates     |
| LLM provider unavailability                 | Medium    | High   | Provider-agnostic architecture; fallback to rule-based scoring    |
| Adoption resistance from managers           | Medium    | Medium | Manager dashboard, clear explanations, low-friction UX             |
| Data privacy concerns                       | Medium    | High   | Role-based access, audit logging, data encryption, GDPR-ready     |
| Performance degradation at scale            | Low       | Medium | Redis caching, pagination, DB indexes, async recommendation jobs  |

---

## 13. Release Milestones

| Milestone | Name                          | Scope                                              | Target Sprint |
|-----------|-------------------------------|----------------------------------------------------|---------------|
| M0        | Foundation & Scaffolding      | Monorepo, docs, Docker, health endpoints           | Sprint 0-1    |
| M1        | Auth & RBAC                   | Registration, login, roles, password reset          | Sprint 2      |
| M2        | Developer Profile             | Full profile CRUD, skills, experience               | Sprint 3      |
| M3        | Manager Dashboard             | Team overview, search, talent grid                  | Sprint 4      |
| M4        | Assignment Workflow + AI Recs | Task creation, AI recommendations, assignment flow  | Sprint 5-6    |
| M5        | Notifications & Analytics     | In-app + email notifications, analytics dashboard   | Sprint 7      |
| M6        | Integrations (MVP+)           | GitHub, Jira, Slack                                 | Sprint 8      |

---

## 14. Open Questions

| #  | Question                                                        | Owner         | Status   |
|----|-----------------------------------------------------------------|---------------|----------|
| O1 | Should skill proficiency be self-assessed or peer-verified?     | Product       | Open     |
| O2 | Should the AI provide a "second-best" alternative explicitly?   | Architecture  | Open     |
| O3 | Should developers see who was recommended but not selected?     | Product       | Open     |
| O4 | What is the retention policy for recommendation history?        | Architecture  | Open     |
| O5 | Should bandwidth be auto-calculated from active assignments?   | Engineering   | Open     |

---

## 15. Glossary

| Term              | Definition                                                         |
|-------------------|-------------------------------------------------------------------|
| Talent Intelligence| Data-driven insight into team capabilities and capacity           |
| Bandwidth         | A developer's available capacity for new work (percentage)        |
| Assignment        | A formal allocation of a task to a developer                       |
| Recommendation    | AI-generated ranked list of best-fit developers for a task          |
| Profile Completeness | A score reflecting how complete a developer's profile is         |
| Composite Score   | Weighted sum of all matching dimension scores                      |
| RBAC              | Role-Based Access Control                                         |
| ADR               | Architecture Decision Record                                       |

---

## 16. Document History

| Version | Date       | Author           | Changes         |
|---------|------------|-------------------|------------------|
| 1.0.0   | 2026-07-02 | Chief Architect   | Initial draft    |

---

*This document is a living artifact. All changes must be tracked in the Document History section and reflected in the change log.*
