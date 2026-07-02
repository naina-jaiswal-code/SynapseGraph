# API Design

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |
| Spec          | OpenAPI 3.0    |
| Base URL      | `/api/v1`      |

---

## 1. API Design Principles

| Principle | Implementation |
|-----------|----------------|
| RESTful | Resource-oriented URLs, HTTP methods map to CRUD |
| Versioned | URL versioning (`/api/v1/`) |
| Consistent | Standard request/response envelopes, pagination, errors |
| Secure | JWT Bearer auth, RBAC per endpoint, rate limiting |
| Documented | Auto-generated OpenAPI 3.0 via springdoc-openapi |
| Idempotent | Mutation endpoints support `Idempotency-Key` header |
| Pagination | Cursor-based for lists, max 100 per page |
| Filtering | Query parameters for filter/sort |
| Errors | RFC 7807 Problem Details format |

---

## 2. Authentication

All endpoints (except `/auth/register`, `/auth/login`, `/auth/verify-email`, `/auth/forgot-password`, `/auth/reset-password`) require:

```
Authorization: Bearer <access_token>
```

---

## 3. Standard Response Envelope

### 3.1 Success Response

```json
{
  "success": true,
  "data": { ... },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

### 3.2 Error Response (RFC 7807)

```json
{
  "type": "https://synapsegraph.com/errors/invalid-credentials",
  "title": "Invalid Credentials",
  "status": 401,
  "detail": "Email or password is incorrect",
  "instance": "/api/v1/auth/login",
  "timestamp": "2026-07-02T15:30:00Z",
  "correlationId": "corr-uuid-123"
}
```

### 3.3 Validation Error

```json
{
  "type": "https://synapsegraph.com/errors/validation",
  "title": "Validation Failed",
  "status": 422,
  "detail": "The request body contains validation errors",
  "instance": "/api/v1/profiles",
  "errors": [
    {
      "field": "bio",
      "message": "Bio must not exceed 2000 characters"
    },
    {
      "field": "title",
      "message": "Title must not be blank"
    }
  ]
}
```

### 3.4 Paginated Response

```json
{
  "success": true,
  "data": [ ... ],
  "pagination": {
    "page": 0,
    "size": 20,
    "totalElements": 150,
    "totalPages": 8,
    "hasNext": true,
    "hasPrevious": false
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

---

## 4. HTTP Status Codes

| Code | Meaning | Usage |
|------|---------|-------|
| 200 | OK | Successful GET, PUT, PATCH |
| 201 | Created | Successful POST (resource created) |
| 204 | No Content | Successful DELETE |
| 400 | Bad Request | Malformed request |
| 401 | Unauthorized | Missing or invalid token |
| 403 | Forbidden | Insufficient permissions |
| 404 | Not Found | Resource not found |
| 409 | Conflict | Duplicate resource or state conflict |
| 422 | Unprocessable Entity | Validation error |
| 429 | Too Many Requests | Rate limited |
| 500 | Internal Server Error | Unexpected server error |
| 503 | Service Unavailable | Dependency failure (AI service, DB) |

---

## 5. API Endpoints

### 5.1 Authentication (`/api/v1/auth`)

| Method | Path | Description | Auth | Roles |
|--------|------|-------------|------|-------|
| POST | `/auth/register` | Register new user | None | — |
| POST | `/auth/login` | Login and receive tokens | None | — |
| POST | `/auth/refresh` | Refresh access token | Refresh token | — |
| POST | `/auth/logout` | Logout and invalidate tokens | Bearer | Any |
| POST | `/auth/verify-email` | Verify email with token | None | — |
| POST | `/auth/resend-verification` | Resend verification email | None | — |
| POST | `/auth/forgot-password` | Request password reset email | None | — |
| POST | `/auth/reset-password` | Reset password with token | None | — |
| POST | `/auth/change-password` | Change password (authenticated) | Bearer | Any |
| GET | `/auth/me` | Get current authenticated user | Bearer | Any |

#### POST `/auth/register`

**Request**:
```json
{
  "email": "marcus@example.com",
  "password": "SecurePass#2026",
  "firstName": "Marcus",
  "lastName": "Johnson"
}
```

**Response** (201):
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "email": "marcus@example.com",
    "status": "PENDING_VERIFICATION",
    "message": "Verification email sent to marcus@example.com"
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

#### POST `/auth/login`

**Request**:
```json
{
  "email": "marcus@example.com",
  "password": "SecurePass#2026"
}
```

**Response** (200):
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "eyJhbGciOi...",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "id": "uuid",
      "email": "marcus@example.com",
      "firstName": "Marcus",
      "lastName": "Johnson",
      "roles": ["DEVELOPER"],
      "status": "ACTIVE"
    }
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

---

### 5.2 Users (`/api/v1/users`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/users` | List users (paginated, filterable) | MANAGER, ADMIN |
| GET | `/users/{id}` | Get user by ID | MANAGER, ADMIN (or self) |
| PUT | `/users/{id}` | Update user | ADMIN (or self for limited fields) |
| PUT | `/users/{id}/roles` | Assign roles to user | ADMIN |
| DELETE | `/users/{id}` | Deactivate user | ADMIN |
| GET | `/users/{id}/audit-logs` | Get user's audit history | ADMIN |

---

### 5.3 Profiles (`/api/v1/profiles`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me` | Get own profile | DEVELOPER, MANAGER, ADMIN |
| PUT | `/profiles/me` | Update own profile | DEVELOPER, MANAGER, ADMIN |
| GET | `/profiles/{userId}` | Get profile by user ID | MANAGER, ADMIN (or self) |
| GET | `/profiles` | List profiles (team) | MANAGER, ADMIN |
| GET | `/profiles/me/completeness` | Get profile completeness | DEVELOPER, MANAGER, ADMIN |

#### GET `/profiles` (paginated, filterable)

**Query Parameters**:

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| page | int | 0 | Page number |
| size | int | 20 | Page size (max 100) |
| sort | string | updatedAt,desc | Sort field and direction |
| skill | string | — | Filter by skill name |
| availability | string | — | Filter: AVAILABLE, LOW, UNAVAILABLE |
| search | string | — | Search name, title, bio |

**Response** (200):
```json
{
  "success": true,
  "data": [
    {
      "userId": "uuid",
      "firstName": "Marcus",
      "lastName": "Johnson",
      "title": "Senior Software Engineer",
      "bio": "Backend engineer passionate about distributed systems...",
      "skills": [
        {"name": "Java", "proficiency": "EXPERT"},
        {"name": "Spring Boot", "proficiency": "ADVANCED"},
        {"name": "Distributed Systems", "proficiency": "INTERMEDIATE"}
      ],
      "interests": ["Distributed Systems", "Machine Learning"],
      "bandwidthPct": 60.0,
      "completenessPct": 85.0,
      "availability": "AVAILABLE"
    }
  ],
  "pagination": {
    "page": 0,
    "size": 20,
    "totalElements": 45,
    "totalPages": 3,
    "hasNext": true,
    "hasPrevious": false
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

---

### 5.4 Skills (`/api/v1/skills`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/skills` | List all skills (taxonomy) | Any authenticated |
| GET | `/skills/{id}` | Get skill by ID | Any authenticated |
| GET | `/skills/categories` | List skill categories | Any authenticated |
| POST | `/skills` | Add custom skill (requires approval) | DEVELOPER, MANAGER |
| PUT | `/skills/{id}` | Update skill | ADMIN |
| DELETE | `/skills/{id}` | Remove custom skill | ADMIN |

#### Profile Skills (`/api/v1/profiles/me/skills`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me/skills` | List own skills | DEVELOPER |
| POST | `/profiles/me/skills` | Add skill to profile | DEVELOPER |
| PUT | `/profiles/me/skills/{id}` | Update profile skill | DEVELOPER |
| DELETE | `/profiles/me/skills/{id}` | Remove skill from profile | DEVELOPER |

#### POST `/profiles/me/skills`

**Request**:
```json
{
  "skillId": "skill-uuid",
  "proficiency": "ADVANCED",
  "yearsExperience": 5.0,
  "lastUsedAt": "2026-06-01"
}
```

**Response** (201):
```json
{
  "success": true,
  "data": {
    "id": "dev-skill-uuid",
    "skillId": "skill-uuid",
    "skillName": "Java",
    "proficiency": "ADVANCED",
    "yearsExperience": 5.0,
    "lastUsedAt": "2026-06-01"
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

---

### 5.5 Interests (`/api/v1/interests`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/interests` | List all interests (taxonomy) | Any authenticated |
| POST | `/interests` | Add custom interest | DEVELOPER, MANAGER |
| DELETE | `/interests/{id}` | Remove custom interest | ADMIN |

#### Profile Interests (`/api/v1/profiles/me/interests`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me/interests` | List own interests | DEVELOPER |
| POST | `/profiles/me/interests` | Add interest to profile | DEVELOPER |
| DELETE | `/profiles/me/interests/{id}` | Remove interest from profile | DEVELOPER |

---

### 5.6 Projects (`/api/v1/profiles/me/projects`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me/projects` | List own projects | DEVELOPER |
| POST | `/profiles/me/projects` | Add project | DEVELOPER |
| PUT | `/profiles/me/projects/{id}` | Update project | DEVELOPER |
| DELETE | `/profiles/me/projects/{id}` | Remove project | DEVELOPER |

---

### 5.7 Career Goals (`/api/v1/profiles/me/career-goals`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me/career-goals` | Get career goals | DEVELOPER |
| PUT | `/profiles/me/career-goals` | Update career goals | DEVELOPER |

---

### 5.8 Bandwidth & Availability (`/api/v1/profiles/me`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/profiles/me/bandwidth` | Get current bandwidth | DEVELOPER |
| PUT | `/profiles/me/bandwidth` | Set bandwidth | DEVELOPER |
| GET | `/profiles/me/availability` | List availability windows | DEVELOPER |
| POST | `/profiles/me/availability` | Add availability window | DEVELOPER |
| DELETE | `/profiles/me/availability/{id}` | Remove availability window | DEVELOPER |

---

### 5.9 Tasks (`/api/v1/tasks`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/tasks` | List tasks (manager: own, developer: assigned) | MANAGER, DEVELOPER |
| GET | `/tasks/{id}` | Get task by ID | MANAGER, DEVELOPER (if assigned) |
| POST | `/tasks` | Create task | MANAGER, ADMIN |
| PUT | `/tasks/{id}` | Update task | MANAGER (creator), ADMIN |
| DELETE | `/tasks/{id}` | Cancel task | MANAGER (creator), ADMIN |
| POST | `/tasks/{id}/requirements` | Add requirement to task | MANAGER |
| PUT | `/tasks/{id}/requirements/{reqId}` | Update requirement | MANAGER |
| DELETE | `/tasks/{id}/requirements/{reqId}` | Remove requirement | MANAGER |

#### POST `/tasks`

**Request**:
```json
{
  "title": "Build distributed tracing for microservices",
  "description": "Implement OpenTelemetry-based tracing across 12 microservices...",
  "domain": "Backend",
  "complexity": "HIGH",
  "startDate": "2026-08-01",
  "deadline": "2026-10-15",
  "estimatedDurationDays": 45,
  "requirements": [
    {
      "skillId": "skill-uuid-1",
      "minProficiency": "ADVANCED",
      "weight": 1.0
    },
    {
      "skillId": "skill-uuid-2",
      "minProficiency": "INTERMEDIATE",
      "weight": 0.8
    }
  ]
}
```

**Response** (201):
```json
{
  "success": true,
  "data": {
    "id": "task-uuid",
    "title": "Build distributed tracing for microservices",
    "description": "Implement OpenTelemetry-based tracing...",
    "domain": "Backend",
    "complexity": "HIGH",
    "status": "OPEN",
    "createdBy": "manager-uuid",
    "startDate": "2026-08-01",
    "deadline": "2026-10-15",
    "estimatedDurationDays": 45,
    "requirements": [
      {
        "id": "req-uuid-1",
        "skillId": "skill-uuid-1",
        "skillName": "Java",
        "minProficiency": "ADVANCED",
        "weight": 1.0
      }
    ],
    "recommendationStatus": "PENDING",
    "createdAt": "2026-07-02T15:30:00Z"
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

---

### 5.10 Recommendations (`/api/v1/tasks/{taskId}/recommendations`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/tasks/{taskId}/recommendations` | List recommendations for task | MANAGER (creator), ADMIN |
| GET | `/tasks/{taskId}/recommendations/{id}` | Get recommendation detail | MANAGER, ADMIN |
| POST | `/tasks/{taskId}/recommendations/regenerate` | Trigger recommendation regeneration | MANAGER, ADMIN |
| POST | `/tasks/{taskId}/recommendations/{id}/feedback` | Submit feedback on recommendation | MANAGER, ADMIN |
| POST | `/tasks/{taskId}/recommendations/{id}/shortlist` | Shortlist a recommendation | MANAGER, ADMIN |

#### GET `/tasks/{taskId}/recommendations`

**Response** (200):
```json
{
  "success": true,
  "data": [
    {
      "id": "rec-uuid",
      "rank": 1,
      "developerId": "dev-uuid",
      "developerName": "Marcus Johnson",
      "developerTitle": "Senior Software Engineer",
      "compositeScore": 87.5,
      "confidence": "HIGH",
      "dimensionScores": {
        "skillMatch": 92,
        "experienceRelevance": 88,
        "interestAlignment": 85,
        "bandwidthAvailability": 80,
        "careerGoalAlignment": 90,
        "historicalPerformance": 75
      },
      "explanation": "Marcus is an excellent match for this task...",
      "potentialConcerns": null,
      "status": "GENERATED",
      "shortlisted": false,
      "generatedAt": "2026-07-02T15:30:00Z"
    }
  ],
  "timestamp": "2026-07-02T15:30:00Z"
}
```

#### POST `/tasks/{taskId}/recommendations/{id}/feedback`

**Request**:
```json
{
  "feedbackType": "ACCEPTED",
  "reason": "Perfect match for the task requirements",
  "overrideDeveloperId": null
}
```

---

### 5.11 Assignments (`/api/v1/tasks/{taskId}/assignments`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/tasks/{taskId}/assignments` | List assignments for task | MANAGER, DEVELOPER (if assigned) |
| POST | `/tasks/{taskId}/assignments` | Create assignment request | MANAGER, ADMIN |
| GET | `/tasks/{taskId}/assignments/{id}` | Get assignment detail | MANAGER, DEVELOPER (if assigned) |
| POST | `/tasks/{taskId}/assignments/{id}/accept` | Developer accepts | DEVELOPER |
| POST | `/tasks/{taskId}/assignments/{id}/decline` | Developer declines | DEVELOPER |
| POST | `/tasks/{taskId}/assignments/{id}/complete` | Manager completes | MANAGER, ADMIN |
| POST | `/tasks/{taskId}/assignments/{id}/cancel` | Manager cancels | MANAGER, ADMIN |
| GET | `/assignments` | List assignments for current user | DEVELOPER, MANAGER |

#### POST `/tasks/{taskId}/assignments`

**Request**:
```json
{
  "developerId": "dev-uuid",
  "allocationPct": 100.0,
  "message": "Hi Marcus, I think you'd be perfect for this. Let me know if you're interested."
}
```

**Response** (201):
```json
{
  "success": true,
  "data": {
    "id": "assignment-uuid",
    "taskId": "task-uuid",
    "taskTitle": "Build distributed tracing for microservices",
    "developerId": "dev-uuid",
    "developerName": "Marcus Johnson",
    "managerId": "manager-uuid",
    "managerName": "Sarah Chen",
    "status": "PENDING",
    "allocationPct": 100.0,
    "message": "Hi Marcus, I think you'd be perfect for this...",
    "assignedAt": "2026-07-02T15:30:00Z"
  },
  "timestamp": "2026-07-02T15:30:00Z"
}
```

#### POST `/tasks/{taskId}/assignments/{id}/decline`

**Request**:
```json
{
  "reason": "I'm currently at capacity with the service mesh migration project."
}
```

---

### 5.12 Notifications (`/api/v1/notifications`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/notifications` | List notifications (paginated) | Any |
| GET | `/notifications/unread-count` | Get unread count | Any |
| PUT | `/notifications/{id}/read` | Mark as read | Any |
| PUT | `/notifications/read-all` | Mark all as read | Any |
| DELETE | `/notifications/{id}` | Archive notification | Any |
| GET | `/notifications/preferences` | Get notification preferences | Any |
| PUT | `/notifications/preferences` | Update preferences | Any |

---

### 5.13 Analytics (`/api/v1/analytics`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/analytics/team` | Team analytics | MANAGER |
| GET | `/analytics/team/skill-distribution` | Skill distribution chart data | MANAGER |
| GET | `/analytics/team/workload` | Workload distribution | MANAGER |
| GET | `/analytics/team/assignments` | Assignment history | MANAGER |
| GET | `/analytics/team/recommendation-effectiveness` | Recommendation effectiveness | MANAGER |
| GET | `/analytics/org` | Org-level analytics | ADMIN |
| GET | `/analytics/org/skill-gaps` | Skill gap analysis | ADMIN |
| GET | `/analytics/org/utilization` | Utilization trends | ADMIN |
| GET | `/analytics/me` | Developer self-analytics | DEVELOPER |

---

### 5.14 Integrations (`/api/v1/integrations`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/integrations` | List configured integrations | ADMIN |
| POST | `/integrations/github/connect` | Connect GitHub | DEVELOPER |
| DELETE | `/integrations/github` | Disconnect GitHub | DEVELOPER |
| POST | `/integrations/github/sync` | Trigger GitHub sync | DEVELOPER |
| POST | `/integrations/jira/connect` | Connect Jira | MANAGER, ADMIN |
| DELETE | `/integrations/jira` | Disconnect Jira | MANAGER, ADMIN |
| POST | `/integrations/slack/connect` | Connect Slack | ADMIN |
| DELETE | `/integrations/slack` | Disconnect Slack | ADMIN |

---

### 5.15 Admin (`/api/v1/admin`)

| Method | Path | Description | Roles |
|--------|------|-------------|-------|
| GET | `/admin/audit-logs` | List audit logs (paginated, filterable) | ADMIN |
| GET | `/admin/org-settings` | Get org settings | ADMIN |
| PUT | `/admin/org-settings` | Update org settings | ADMIN |
| PUT | `/admin/org-settings/rec-weights` | Update recommendation weights | ADMIN |
| GET | `/admin/system-health` | Get system health status | ADMIN |

---

### 5.16 Health & Monitoring

| Method | Path | Description | Auth |
|--------|------|-------------|------|
| GET | `/actuator/health` | Health check (liveness) | None |
| GET | `/actuator/info` | App info | None |
| GET | `/actuator/metrics` | Metrics | Admin (prod) |

---

## 6. Rate Limiting

| Endpoint Category | Rate Limit | Key |
|-------------------|------------|-----|
| Auth (login, register) | 5/min | IP address |
| Auth (other) | 10/min | IP address |
| Standard API | 100/min | User ID |
| Recommendation regeneration | 1/min | User ID + task ID |
| Analytics export | 5/min | User ID |

Rate limit headers:

```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1720000000
```

---

## 7. Idempotency

Mutation endpoints (POST, PUT, DELETE) support the `Idempotency-Key` header:

```
Idempotency-Key: client-generated-uuid
```

- Server stores the key with the response for 24 hours.
- If the same key is received again, the original response is returned.
- Prevents duplicate operations from retries.

---

## 8. API Versioning Strategy

- URL versioning: `/api/v1/`, `/api/v2/`
- Breaking changes require a new major version.
- Non-breaking changes (adding fields, endpoints) do not require version bump.
- Old versions supported for 6 months after new version release.
- Deprecation notice in `Deprecation` and `Sunset` HTTP headers.

---

## 9. OpenAPI Specification

The full OpenAPI 3.0 specification is auto-generated by `springdoc-openapi` and served at:

- **Swagger UI**: `/swagger-ui.html`
- **OpenAPI JSON**: `/v3/api-docs`
- **OpenAPI YAML**: `/v3/api-docs.yaml`

The generated spec is checked into `packages/api-contracts/openapi.yaml` for frontend code generation and external consumers.

---

## 10. WebSocket (Future)

For real-time notifications (Phase 2):

| Event | Direction | Payload |
|-------|-----------|---------|
| `notification.new` | Server → Client | Notification object |
| `assignment.status_changed` | Server → Client | Assignment status update |
| `recommendation.ready` | Server → Client | Task ID + recommendation count |

Connection: `wss://host/ws/notifications` with JWT in query param or auth header.

---

*This API design document is the contract between frontend and backend. Changes require coordinated updates to both the OpenAPI spec, frontend API client, and this document.*
