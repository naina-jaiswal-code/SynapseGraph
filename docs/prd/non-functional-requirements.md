# Non-Functional Requirements

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## NFR-01: Performance

### NFR-01.1: API Response Times

| Operation Type                 | Target (p95) | Target (p99) |
|-------------------------------|--------------|--------------|
| Simple CRUD (GET, list)        | 200ms        | 500ms        |
| Complex query (join, filter)   | 500ms        | 1000ms       |
| Paginated list with filters    | 300ms        | 800ms        |
| Mutation (create, update)      | 300ms        | 700ms        |
| AI recommendation generation   | 5000ms       | 10000ms      |
| File upload (avatar)           | 3000ms       | 8000ms       |

### NFR-01.2: Frontend Performance

| Metric                        | Target                          |
|-------------------------------|---------------------------------|
| First Contentful Paint (FCP)  | < 1.5s                          |
| Largest Contentful Paint (LCP)| < 2.5s                          |
| Time to Interactive (TTI)     | < 3.5s                          |
| Cumulative Layout Shift (CLS)| < 0.1                           |
| First Input Delay (FID)       | < 100ms                         |
| Bundle size (initial)         | < 300KB gzipped                 |

### NFR-01.3: Database Performance

| Metric                         | Target                        |
|-------------------------------|-------------------------------|
| Query execution (indexed)      | < 50ms                        |
| Query execution (complex join) | < 200ms                       |
| Connection pool acquire        | < 10ms                        |
| Transaction commit             | < 100ms                       |

### NFR-01.4: Concurrency

| Metric                              | Target (MVP)     | Target (Scale) |
|-------------------------------------|-----------------|----------------|
| Concurrent API requests             | 500/sec         | 5000/sec       |
| Concurrent users per org            | 500             | 5000           |
| WebSocket connections               | 200             | 2000           |
| AI recommendation concurrent jobs   | 10              | 50             |

---

## NFR-02: Scalability

### NFR-02.1: Horizontal Scalability

- The backend must be stateless to allow horizontal scaling behind a load balancer.
- Session state is stored in Redis, not in application memory.
- AI recommendation jobs are queued and processed by worker instances.
- File uploads (avatars, documents) are stored in object storage, not local disk.

### NFR-02.2: Database Scalability

- Read replicas supported for analytics queries (future).
- Partitioning strategy designed for `audit_logs` and `notifications` (high-volume tables).
- Connection pooling via HikariCP (max pool size: 20 per instance).
- Query pagination enforced (max page size: 100).

### NFR-02.3: Data Volume Estimates (MVP)

| Entity               | Estimated Volume (per org, 1 year) |
|----------------------|-------------------------------------|
| Users                | 500                                 |
| Profiles             | 500                                 |
| Skills               | 5,000                               |
| Projects             | 10,000                              |
| Tasks                | 5,000                               |
| Recommendations      | 50,000                              |
| Assignments          | 10,000                              |
| Notifications        | 100,000                             |
| Audit logs           | 500,000                             |

---

## NFR-03: Availability

| Metric                | MVP Target   | Production Target |
|-----------------------|--------------|-------------------|
| Uptime                | 99.5%        | 99.9%             |
| Planned downtime       | < 2h/month   | < 1h/month        |
| RTO (Recovery Time)   | < 4h         | < 1h              |
| RPO (Recovery Point)  | < 1h         | < 15min           |

### Availability Strategy

- Health check endpoints for all services (`/actuator/health`).
- Docker Compose `restart: unless-stopped` for local dev.
- Kubernetes liveness and readiness probes for production.
- Graceful shutdown handling (Spring Boot `server.shutdown=graceful`).
- Circuit breaker pattern for AI service calls (Resilience4j).

---

## NFR-04: Security

### NFR-04.1: Authentication Security

- Passwords hashed with bcrypt (cost factor >= 12).
- JWT access tokens: 15-minute expiry, signed with HS256 (HMAC-SHA256).
- JWT refresh tokens: 7-day expiry, rotating, stored as httpOnly cookie.
- Refresh token rotation with reuse detection (token family compromise).
- Account lockout after 5 failed attempts (15-minute lockout).
- Rate limiting on auth endpoints (5 requests/minute per IP).

### NFR-04.2: Authorization Security

- Role-based access control enforced at controller and service layers.
- Method-level security via Spring Security `@PreAuthorize`.
- Data-level isolation: developers cannot access other developers' private profile data.
- Admin-only operations require re-authentication (sensitive actions).

### NFR-04.3: Data Security

- All data in transit encrypted via TLS 1.2+ (TLS 1.3 preferred).
- Database connections encrypted via SSL (in production).
- Redis connections encrypted via TLS (in production).
- Sensitive fields (emails) encrypted at rest using AES-256.
- API keys and secrets stored in environment variables / vault, never in code.
- `.env` files are git-ignored and never committed.

### NFR-04.4: Input Security

- All API inputs validated (bean validation with Jakarta Validation).
- SQL injection prevention via JPA parameterized queries (no native string concatenation).
- XSS prevention via React output escaping (no `dangerouslySetInnerHTML`).
- CSRF protection for cookie-based auth endpoints.
- File uploads validated by type and size (max 5MB for avatars).
- Request body size limited (max 1MB for standard APIs, 10MB for file uploads).

### NFR-04.5: API Security

- CORS configured with explicit allowed origins (no wildcard in production).
- Security headers: X-Content-Type-Options, X-Frame-Options, Strict-Transport-Security, Content-Security-Policy.
- API rate limiting: 100 requests/minute per authenticated user.
- Bulk operations rate-limited separately.

### NFR-04.6: Secrets Management

- No secrets in source code, Dockerfiles, or docker-compose files.
- Local development uses `.env` files (git-ignored).
- CI/CD uses GitHub Actions secrets.
- Production uses Kubernetes secrets or external vault (future).

---

## NFR-05: Reliability

### NFR-05.1: Error Handling

- All API errors return standardized error response format (RFC 7807 Problem Details).
- No stack traces exposed to clients (logged server-side only).
- AI service failures fall back to rule-based scoring with degraded confidence.
- External integration failures are retried with exponential backoff (max 3 retries).

### NFR-05.2: Data Integrity

- Database transactions enforce ACID properties.
- Foreign key constraints enforced at database level.
- Soft deletes for user-visible entities (never hard delete audit-relevant data).
- Optimistic locking via version fields for concurrent updates.
- Idempotency keys supported for mutation endpoints.

### NFR-05.3: Background Job Reliability

- AI recommendation jobs are persisted in a job queue table before processing.
- Failed jobs are retried (max 3 attempts) with exponential backoff.
- Dead letter queue for permanently failed jobs.
- Job status is queryable via API.

---

## NFR-06: Observability

### NFR-06.1: Logging

- Structured JSON logging (Logback + Logstash encoder).
- Log levels: TRACE, DEBUG, INFO, WARN, ERROR.
- All API requests logged with: method, path, status, duration, user ID, correlation ID.
- All mutations audit-logged with: actor, action, entity, before/after, timestamp.
- PII is masked in logs (emails, tokens, passwords).
- Log retention: 30 days (hot), 90 days (cold storage).

### NFR-06.2: Metrics

- Application metrics exposed via Spring Boot Actuator + Micrometer.
- Key metrics: request count, latency histogram, error rate, DB connection pool, Redis ops, AI job queue depth.
- JVM metrics: heap usage, GC pauses, thread count.
- Custom business metrics: recommendations generated, assignments created, profile completeness avg.

### NFR-06.3: Tracing

- Distributed tracing via OpenTelemetry (future, Phase 2).
- Correlation IDs propagated across service calls.
- Trace context included in log entries.

### NFR-06.4: Alerting

- Alert on: error rate > 5%, p95 latency > 1s, AI job queue > 50, DB connection pool > 80% utilized.
- Alert channels: Slack webhook (configurable).
- Alert deduplication to prevent noise.

---

## NFR-07: Maintainability

### NFR-07.1: Code Quality

- Backend test coverage: > 80% (JaCoCo enforced in CI).
- Frontend test coverage: > 70% (Jest + React Testing Library).
- Linting: Checkstyle/SpotBugs for Java, ESLint + Prettier for TypeScript.
- No compiler warnings allowed (CI fails on warnings).
- Cyclomatic complexity max: 15 per method.

### NFR-07.2: API Documentation

- OpenAPI 3.0 specification auto-generated from code (springdoc-openapi).
- All endpoints documented with: summary, description, parameters, request/response schemas, error codes, auth requirements.
- API spec is versioned and published with each release.
- Breaking changes require version bump and migration guide.

### NFR-07.3: Architecture Documentation

- Architecture Decision Records (ADRs) for all significant decisions.
- C4 model diagrams (Context, Container, Component, Code levels).
- Database ERD maintained and updated with schema changes.
- All docs versioned alongside code in the monorepo.

### NFR-07.4: Build & Deployment

- Single command to build all services: `./scripts/build/build-all.sh`.
- Single command to start local dev: `docker compose up -d`.
- CI pipeline: lint → test → build → package → integration test.
- CD pipeline: build image → push to registry → deploy (Kubernetes in prod).
- Build reproducibility: locked dependency versions (Maven lock, pnpm lock).

---

## NFR-08: Compatibility

### NFR-08.1: Browser Support

| Browser             | Minimum Version |
|---------------------|------------------|
| Chrome              | 110+             |
| Firefox             | 110+             |
| Safari              | 16+              |
| Edge                | 110+             |

### NFR-08.2: Runtime Versions

| Component      | Version   |
|----------------|-----------|
| Java           | 21 (LTS)  |
| Node.js        | 20 (LTS)  |
| PostgreSQL     | 16        |
| Redis          | 7.2       |
| Next.js        | 14+       |
| React          | 18+       |
| Spring Boot    | 3.3+      |

---

## NFR-09: Internationalization

- UI strings externalized (react-i18next).
- Date/time formatting via `Intl` API with user timezone.
- MVP supports English only; architecture supports adding locales without code changes.
- Backend stores all timestamps in UTC; frontend converts to user timezone.

---

## NFR-10: Accessibility

- WCAG 2.1 Level AA compliance target.
- All interactive elements keyboard navigable.
- ARIA labels on dynamic content.
- Color contrast ratio minimum 4.5:1 for normal text.
- Screen reader compatible (tested with NVDA and VoiceOver).

---

## NFR-11: Compliance

### NFR-11.1: Data Privacy (GDPR-ready)

- Users can export their data (data portability).
- Users can request account deletion (right to erasure).
- Data retention policies defined per entity type.
- Consent tracking for data processing.
- PII fields identified and access-controlled.

### NFR-11.2: Audit Trail

- All create/update/delete operations audit-logged.
- Audit logs are immutable (append-only).
- Audit logs include: actor ID, action, entity type, entity ID, timestamp, before/after JSON diff, IP address, user agent.
- Audit logs retained for 1 year minimum.

---

*Non-functional requirements are enforced via CI pipeline, code review, and automated testing. Violations block merging.*
