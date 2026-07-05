# Implementation Plan — Remaining Sprints

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Active         |
| Scope         | Sprint 5-6 leftover, Sprint 7, Sprint 8 |

---

## 1. Current State

| Sprint | Tasks | Completed | Remaining |
|--------|-------|-----------|-----------|
| Sprint 0: Foundation | 40 | 40 | 0 |
| Sprint 2: Auth & RBAC | 20 | 20 | 0 |
| Sprint 3: Developer Profile | 20 | 20 | 0 |
| Sprint 4: Manager Dashboard | 9 | 9 | 0 |
| Sprint 5-6: Assignment + AI | 25 | 24 | **1** |
| Sprint 7: Notifications & Analytics | 14 | 0 | **14** |
| Sprint 8: Integrations | 5 | 0 | **5** |
| **Total** | **133** | **113** | **20** |

**Remaining effort**: 20 tasks, ~49 estimated hours.

---

## 2. Sprint 5-6 Leftover: SG-424

### Task: Assignment Detail + Complete Flow (Manager)

**Why it was deferred**: The assignment accept/decline flow for developers was built in Sprint 5-6, but the manager-side completion and detail view was not. This is a P0 gap.

### Backend Changes

No new backend work needed — `AssignmentService.completeAssignment()` and `AssignmentService.cancelAssignment()` are already implemented. The `AssignmentController` already has the endpoints:
- `POST /api/v1/tasks/{taskId}/assignments/{id}/complete`
- `POST /api/v1/tasks/{taskId}/assignments/{id}/cancel`
- `GET /api/v1/tasks/{taskId}/assignments`

### Frontend Changes

| File | Description |
|------|-------------|
| `src/app/(dashboard)/tasks/[id]/assignments/page.tsx` | New page: list all assignments for a task, show status badges, allow manager to complete or cancel |
| `src/components/assignment/AssignmentDetailCard.tsx` | Card showing assignment details (developer, status, dates, message, decline reason) with action buttons for manager (Complete, Cancel) and developer (Accept, Decline) |
| `src/components/assignment/CompleteDialog.tsx` | Modal for completing an assignment: outcome summary textarea + performance rating (1-5 stars) |

### Implementation Steps

1. Create `AssignmentDetailCard` component showing all assignment fields with status-appropriate action buttons
2. Create `CompleteDialog` modal with outcome summary + rating
3. Create `assignments/page.tsx` under `tasks/[id]/` that fetches `GET /tasks/{taskId}/assignments` and renders cards
4. Wire up Complete button → `taskApi.completeAssignment()` → toast → refresh
5. Wire up Cancel button → confirm dialog → `taskApi.cancelAssignment()` → toast → refresh
6. Add link from task detail page to assignments page

### Estimated Effort: 3 hours

---

## 3. Sprint 7: Notifications & Analytics (M5)

### 3.1 Overview

Sprint 7 has two parallel tracks that can be developed independently:
- **Track A: Notifications** (SG-500 through SG-505, SG-509 through SG-511) — in-app + email notification system
- **Track B: Analytics** (SG-506 through SG-508, SG-512 through SG-513) — full team and org analytics
- **Track C: Tests** (SG-514) — component tests for both tracks

### 3.2 Track A: Notifications

#### 3.2.1 Backend — Notification Domain & Repository (SG-500)

**Database tables** (already created in Flyway V9):
- `notifications` — id, user_id, type, title, message, read, read_at, metadata (JSONB), archived, created_at, updated_at, version, deleted
- `notification_preferences` — id, user_id, type, in_app_enabled, email_enabled, dnd_start (TIME), dnd_end (TIME), unique(user_id, type)

**Notification types** (9 types per CHECK constraint):
`ASSIGNMENT_REQUEST`, `ASSIGNMENT_ACCEPTED`, `ASSIGNMENT_DECLINED`, `ASSIGNMENT_COMPLETED`, `ASSIGNMENT_CANCELLED`, `RECOMMENDATION_READY`, `TASK_STATUS_CHANGED`, `PROFILE_UPDATE_SUGGESTION`, `ROLE_CHANGED`

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `NotificationType.java` | `notification.domain` | Enum with all 9 notification types |
| `Notification.java` | `notification.domain` | JPA entity mapping to `notifications` table. Fields: id, userId (UUID), type (NotificationType enum), title, message, read (boolean), readAt (Instant), metadata (String JSONB), archived (boolean). Common columns + @PrePersist/@PreUpdate. |
| `NotificationPreference.java` | `notification.domain` | JPA entity mapping to `notification_preferences` table. Fields: id, userId, type, inAppEnabled, emailEnabled, dndStart (LocalTime), dndEnd (LocalTime). Common columns. |
| `NotificationRepository.java` | `notification.repository` | `findByUserId(UUID, Pageable)`, `findByUserIdAndReadFalse(UUID)`, `countByUserIdAndReadFalse(UUID)`, `findByUserIdAndArchivedFalse(UUID, Pageable)` |
| `NotificationPreferenceRepository.java` | `notification.repository` | `findByUserId(UUID)`, `findByUserIdAndType(UUID, String)` |

**Estimated effort**: 2 hours

#### 3.2.2 Backend — NotificationService (SG-501)

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `NotificationService.java` | `notification.service` | Core notification CRUD + business logic |
| `NotificationResponse.java` | `notification.dto` | Response record: id, type, title, message, read, readAt, metadata, createdAt |
| `NotificationPreferenceResponse.java` | `notification.dto` | Response record: id, type, inAppEnabled, emailEnabled, dndStart, dndEnd |
| `NotificationPreferenceRequest.java` | `notification.dto` | Update request: type, inAppEnabled, emailEnabled, dndStart, dndEnd |

**NotificationService methods**:

```
createNotification(UUID userId, NotificationType type, String title, String message, Map<String, Object> metadata)
  → Creates a Notification record, saves to DB
  → Checks notification preferences: if inAppEnabled, saves; if emailEnabled, triggers email
  → Respects DND window (dnd_start/dnd_end) — if current time is in DND, skip email
  → Returns void (fire-and-forget)

getNotifications(UUID userId, Pageable pageable)
  → findByUserIdAndArchivedFalse, paginated
  → Returns PageResponse<NotificationResponse>

getUnreadCount(UUID userId)
  → countByUserIdAndReadFalse
  → Returns int

markAsRead(UUID notificationId)
  → Find notification, set read=true, readAt=now()
  → Save

markAllAsRead(UUID userId)
  → Find all unread for user, batch update read=true
  → Save all

archiveNotification(UUID notificationId)
  → Set archived=true
  → Save

getPreferences(UUID userId)
  → findByUserId
  → If no preferences exist, create defaults (all enabled, no DND)
  → Return List<NotificationPreferenceResponse>

updatePreference(UUID userId, NotificationPreferenceRequest request)
  → Find or create preference for (userId, type)
  → Update fields
  → Save
```

**Estimated effort**: 3 hours

#### 3.2.3 Backend — Email Notification Service (SG-503)

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `EmailService.java` | `notification.service` | Sends emails via Spring's `JavaMailSender` |
| `EmailNotificationService.java` | `notification.service` | Orchestrates email notifications, checks preferences + DND |

**EmailService**:
- `@Service`, inject `JavaMailSender` (configured for MailHog in dev, SMTP in prod)
- `sendEmail(String to, String subject, String text)` — simple text email
- `sendHtmlEmail(String to, String subject, String html)` — HTML email (future)
- Config in `application.yml`: `spring.mail.host`, `spring.mail.port`, `spring.mail.username`, `spring.mail.password`
- For dev: MailHog at `mailhog:1025` (no auth)

**EmailNotificationService**:
- `@Service`, inject `EmailService`, `NotificationPreferenceRepository`
- `sendNotificationEmail(UUID userId, NotificationType type, String title, String message)`
  - Find user's email via `UserRepository.findById(userId)`
  - Check preference: if `emailEnabled == false`, skip
  - Check DND window: if current time is within `dndStart` to `dndEnd`, skip
  - Call `emailService.sendEmail(user.getEmail(), title, message)`
  - Log: "Email notification sent to {}"
  - Handle failures gracefully (log error, don't throw)

**pom.xml dependency to add**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

**application.yml config to add**:
```yaml
spring:
  mail:
    host: ${MAIL_HOST:localhost}
    port: ${MAIL_PORT:1025}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail.smtp.auth: false
      mail.smtp.starttls.enable: false
```

**Estimated effort**: 3 hours

#### 3.2.4 Backend — Notification Controller (SG-501, SG-502)

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `NotificationController.java` | `notification.controller` | REST endpoints for notifications + preferences |

**Endpoints** (from API design doc):

| Method | Path | Description | Auth |
|--------|------|-------------|------|
| GET | `/api/v1/notifications` | List notifications (paginated) | Any authenticated |
| GET | `/api/v1/notifications/unread-count` | Get unread count | Any authenticated |
| PUT | `/api/v1/notifications/{id}/read` | Mark as read | Any authenticated |
| PUT | `/api/v1/notifications/read-all` | Mark all as read | Any authenticated |
| DELETE | `/api/v1/notifications/{id}` | Archive notification | Any authenticated |
| GET | `/api/v1/notifications/preferences` | Get preferences | Any authenticated |
| PUT | `/api/v1/notifications/preferences` | Update preference | Any authenticated |

All endpoints use `@AuthenticationPrincipal UserPrincipal` to get the current user's ID.

**Estimated effort**: 1 hour (included in SG-501)

#### 3.2.5 Backend — Integrate Notification Triggers (SG-504)

This is the most critical integration — wiring notification creation into existing flows.

**Approach**: Inject `NotificationService` into `AssignmentService` and `RecommendationService` as a new dependency. Call `notificationService.createNotification()` at the right lifecycle events.

**Integration points**:

| Service Method | Notification Type | Recipient | Title | Message |
|----------------|-------------------|-----------|-------|---------|
| `AssignmentService.createAssignment()` | `ASSIGNMENT_REQUEST` | Developer | "New assignment request" | "You have been assigned to '{taskTitle}'" |
| `AssignmentService.acceptAssignment()` | `ASSIGNMENT_ACCEPTED` | Manager | "Assignment accepted" | "{developerName} accepted the assignment for '{taskTitle}'" |
| `AssignmentService.declineAssignment()` | `ASSIGNMENT_DECLINED` | Manager | "Assignment declined" | "{developerName} declined: {reason}" |
| `AssignmentService.completeAssignment()` | `ASSIGNMENT_COMPLETED` | Developer | "Assignment completed" | "Your assignment for '{taskTitle}' has been marked complete" |
| `AssignmentService.cancelAssignment()` | `ASSIGNMENT_CANCELLED` | Developer | "Assignment cancelled" | "Your assignment for '{taskTitle}' has been cancelled" |
| `RecommendationService` (on AI results saved) | `RECOMMENDATION_READY` | Manager | "Recommendations ready" | "AI has generated {count} recommendations for '{taskTitle}'" |

**Implementation**:
1. Add `NotificationService` as constructor dependency in `AssignmentService`
2. After each lifecycle method's DB save, call `notificationService.createNotification()` with appropriate type, title, message
3. For manager notifications: look up the task's `createdBy` UUID to find the manager
4. For developer notifications: use the assignment's `developerId`
5. Add `NotificationService` to `RecommendationService` — call after AI results are persisted
6. Make notification creation non-blocking (wrap in try-catch, log on failure)

**Files to modify**:
- `matching/service/AssignmentService.java` — add NotificationService injection + calls
- `matching/service/RecommendationService.java` — add NotificationService injection + call

**Estimated effort**: 3 hours

#### 3.2.6 Backend — Notification Tests (SG-505)

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `NotificationServiceTest.java` | `notification.service` | Unit tests for NotificationService |
| `EmailNotificationServiceTest.java` | `notification.service` | Unit tests for EmailNotificationService |

**Test cases for NotificationServiceTest**:
- `createNotification` should persist notification with correct fields
- `getNotifications` should return paginated results for user
- `getUnreadCount` should return correct count
- `markAsRead` should set read=true and readAt
- `markAllAsRead` should update all unread for user
- `archiveNotification` should set archived=true
- `getPreferences` should create defaults if none exist
- `updatePreference` should update existing preference

**Test cases for EmailNotificationServiceTest**:
- Should send email when preference allows
- Should skip email when emailEnabled=false
- Should skip email during DND window
- Should handle email send failure gracefully

**Estimated effort**: 3 hours

#### 3.2.7 Frontend — Notification UI (SG-509, SG-510, SG-511)

**Files to create**:

| File | Description |
|------|-------------|
| `src/lib/api/notification.ts` | Typed API functions for all notification endpoints |
| `src/components/notification/NotificationBell.tsx` | Bell icon in header with unread count badge. Click opens dropdown with recent notifications. Uses SWR for polling (every 30s). |
| `src/components/notification/NotificationItem.tsx` | Single notification item with icon by type, title, message, timestamp, read/unread state. Click marks as read. |
| `src/app/(dashboard)/notifications/page.tsx` | Full notification list page with pagination, mark all as read button, filter by read/unread |
| `src/app/(dashboard)/notifications/preferences/page.tsx` | Notification preferences page: toggle in-app and email per type, DND time window selectors |
| `src/components/notification/NotificationPreferencesForm.tsx` | Form for editing notification preferences |

**NotificationBell design**:
- Fixed in `Header.tsx` — replaces the existing bell icon
- Shows count badge if unread > 0
- Dropdown shows top 5 recent notifications
- "View all" link → `/notifications`
- "Mark all read" button
- Uses SWR with `refreshInterval: 30000` for polling

**Icons by notification type**:
- ASSIGNMENT_REQUEST → `Briefcase`
- ASSIGNMENT_ACCEPTED → `Check`
- ASSIGNMENT_DECLINED → `X`
- ASSIGNMENT_COMPLETED → `CheckCheck`
- ASSIGNMENT_CANCELLED → `XCircle`
- RECOMMENDATION_READY → `Sparkles`
- TASK_STATUS_CHANGED → `RefreshCw`
- PROFILE_UPDATE_SUGGESTION → `UserPlus`
- ROLE_CHANGED → `Shield`

**Estimated effort**: 7 hours (3 + 2 + 2)

### 3.3 Track B: Analytics

#### 3.3.1 Backend — Full TeamAnalyticsService (SG-506)

The existing `TeamAnalyticsService` (Sprint 4) has stubs for `activeTasks`, `pendingAssignments`, `completedAssignments`, and `getAssignmentHistory`. Sprint 7 replaces these stubs with real data.

**Changes to `TeamAnalyticsService.java`**:
- Inject `TaskRepository`, `AssignmentRepository`, `RecommendationRepository`, `RecommendationFeedbackRepository`
- Replace `activeTasks = 0` with actual count: `taskRepository.findByCreatedBy(managerId, Pageable.unpaged()).filter(t -> t.getStatus() == OPEN || ASSIGNED || IN_PROGRESS).count()`
- Replace `pendingAssignments = 0` with: `assignmentRepository.findByManagerId(managerId).filter(a -> a.getStatus() == PENDING).size()`
- Replace `completedAssignments = 0` with: count of assignments with status COMPLETED
- Implement `getAssignmentHistory(managerId)` → list of AssignmentHistoryItem with actual data from AssignmentRepository (developer name from User, task title from Task)
- Add `getRecommendationEffectiveness(managerId)` → new method returning acceptance rate metrics:
  - Total recommendations generated
  - Top-1 acceptance rate (manager chose the #1 recommendation)
  - Top-3 acceptance rate
  - Override rate

**New endpoint** (add to `AnalyticsController`):
- `GET /api/v1/analytics/team/recommendation-effectiveness` → `ApiResponse<RecommendationEffectivenessResponse>`

**New DTO**:
- `RecommendationEffectivenessResponse` — totalRecommendations, top1AcceptanceRate, top3AcceptanceRate, overrideRate

**Files to create/modify**:

| File | Action | Description |
|------|--------|-------------|
| `TeamAnalyticsService.java` | Modify | Replace stubs with real data, add recommendation effectiveness |
| `RecommendationEffectivenessResponse.java` | Create | DTO for effectiveness metrics |
| `AnalyticsController.java` | Modify | Add recommendation-effectiveness endpoint |

**Estimated effort**: 4 hours

#### 3.3.2 Backend — OrgAnalyticsService (SG-507)

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `OrgAnalyticsService.java` | `analytics.service` | Org-level analytics for admins |
| `OrgAnalyticsResponse.java` | `analytics.dto` | Total developers, profile completion stats, skill gap analysis, utilization trends |
| `SkillGapItem.java` | `analytics.dto` | skillName, requiredCount (from task requirements), availableCount (developers with skill), gapScore |
| `UtilizationTrendItem.java` | `analytics.dto` | date, avgBandwidth, activeAssignments, completedAssignments |

**OrgAnalyticsService methods**:

```
getOrgAnalytics()
  → totalDevelopers: count users with DEVELOPER role
  → avgProfileCompleteness: average completenessPct across all profiles
  → totalTasks: count all tasks
  → activeTasks: count tasks with status OPEN/ASSIGNED/IN_PROGRESS
  → totalAssignments: count all assignments
  → completedAssignments: count assignments with status COMPLETED
  → roleDistribution: map of role → count

getSkillGaps()
  → Aggregate all task requirements (skill_id, min_proficiency) across OPEN/ASSIGNED tasks
  → For each skill: count developers who have that skill at or above min_proficiency
  → Gap = requiredCount - availableCount
  → Return sorted by gap descending (biggest gaps first)

getUtilizationTrends()
  → For the last 30 days: group assignments by date
  → Calculate daily avg bandwidth across all developers
  → Calculate daily active/completed assignment counts
  → Return as time series

getDeveloperSelfAnalytics(UUID developerId)
  → Profile completeness trend (current)
  → Assignment history (count by status)
  → Skills growth (current count vs last month — simplified for MVP)
  → Recommendation match rate (how often recommended vs selected)
```

**New endpoints** (add to `AnalyticsController`):

| Method | Path | Description | Auth |
|--------|------|-------------|------|
| GET | `/api/v1/analytics/org` | Org-level analytics | ADMIN |
| GET | `/api/v1/analytics/org/skill-gaps` | Skill gap analysis | ADMIN |
| GET | `/api/v1/analytics/org/utilization` | Utilization trends | ADMIN |
| GET | `/api/v1/analytics/me` | Developer self-analytics | DEVELOPER |

**Estimated effort**: 4 hours

#### 3.3.3 Backend — Analytics Tests (SG-508)

**Files to create**:

| File | Description |
|------|-------------|
| `TeamAnalyticsServiceTest.java` | Extend existing test: add tests for real task/assignment counts, recommendation effectiveness |
| `OrgAnalyticsServiceTest.java` | New: total developers, skill gaps, utilization trends, role distribution |

**Test cases for TeamAnalyticsServiceTest (additions)**:
- Should return correct activeTasks count when tasks exist
- Should return correct pendingAssignments count
- Should return assignment history with real data
- Should calculate recommendation effectiveness correctly

**Test cases for OrgAnalyticsServiceTest**:
- Should return correct total developers
- Should calculate avg profile completeness
- Should identify skill gaps correctly
- Should return role distribution

**Estimated effort**: 3 hours

#### 3.3.4 Frontend — Team Analytics Page (SG-512)

**Files to create**:

| File | Description |
|------|-------------|
| `src/app/(dashboard)/analytics/page.tsx` | Full team analytics page with multiple chart sections |
| `src/components/analytics/RecommendationEffectivenessChart.tsx` | Bar chart showing top-1, top-3 acceptance rates and override rate |
| `src/components/analytics/AssignmentHistoryChart.tsx` | Timeline/list of recent assignments with status badges |

**Page layout**:
1. Page header: "Team Analytics"
2. Summary stats row: Total Tasks, Active Tasks, Completed Assignments, Avg Recommendation Acceptance
3. Two-column grid:
   - Left: Recommendation Effectiveness chart (acceptance rates)
   - Right: Assignment Status Distribution (pie/bar chart)
4. Assignment history timeline section
5. All data fetched via SWR from analytics API

**Estimated effort**: 5 hours

#### 3.3.5 Frontend — Org Analytics Page (SG-513)

**Files to create**:

| File | Description |
|------|-------------|
| `src/app/(dashboard)/analytics/org/page.tsx` | Admin-only org analytics page |
| `src/components/analytics/SkillGapChart.tsx` | Horizontal bar chart showing skill gaps (required vs available) |
| `src/components/analytics/UtilizationTrendChart.tsx` | Line chart showing bandwidth utilization over 30 days |
| `src/components/analytics/RoleDistributionChart.tsx` | Donut chart showing role distribution |

**Page layout**:
1. Page header: "Organization Analytics" (visible to ADMIN only)
2. Summary stats: Total Developers, Avg Profile Completeness, Total Tasks, Role Distribution
3. Skill Gap Analysis chart section
4. Utilization Trends chart section
5. Role Distribution donut chart

**Estimated effort**: 4 hours

### 3.4 Track C: Tests (SG-514)

**Files to create**:

| File | Description |
|------|-------------|
| `src/app/(dashboard)/notifications/notifications.test.tsx` | Tests for notification list page |
| `src/app/(dashboard)/analytics/analytics.test.tsx` | Tests for analytics page rendering |
| `src/components/notification/NotificationBell.test.tsx` | Tests for bell icon + dropdown |

**Estimated effort**: 3 hours

### 3.5 Sprint 7 Execution Order

```mermaid
gantt
    title Week 1 — Parallel Tracks
    dateFormat X
    axisFormat Day %s

    section Track A: Notifications
    SG-500 entities + repos + SG-501 service + controller + DTOs :a1, 0, 1
    SG-503 email service + SG-504 integrate triggers              :a2, after a1, 1
    SG-505 tests                                                  :a3, after a2, 1

    section Track B: Analytics
    SG-506 full TeamAnalyticsService :b1, 0, 1
    SG-507 OrgAnalyticsService       :b2, after b1, 1
    SG-508 tests                     :b3, after b2, 1

    section Track C: Frontend
    SG-509 bell icon + SG-510 list page                              :c1, 3, 1
    SG-511 preferences + SG-512 team analytics page                 :c2, after c1, 1
    SG-513 org analytics page + SG-514 component tests               :c3, after c2, 1
```

**Dependencies**:
- SG-504 depends on SG-501 (need NotificationService before integrating)
- SG-509 depends on SG-501 (need notification API before frontend)
- SG-512 depends on SG-506 (need full analytics API before frontend)
- SG-513 depends on SG-507
- SG-514 depends on SG-509-SG-513

---

## 4. Sprint 8: External Integrations (M6)

### 4.1 Overview

Sprint 8 is P2 (nice-to-have). All integrations are optional — the platform works without them. Each integration can be developed and deployed independently.

### 4.2 GitHub Integration (SG-600)

#### Backend

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `GithubIntegrationService.java` | `integration.service` | OAuth flow + API calls to GitHub |
| `Integration.java` | `integration.domain` | JPA entity for storing integration configs (provider, tokens, user_id, metadata JSONB) |
| `IntegrationRepository.java` | `integration.repository` | `findByUserIdAndProvider(UUID, String)`, `findByUserId(UUID)` |
| `IntegrationResponse.java` | `integration.dto` | Response: id, provider, connected, lastSyncedAt |
| `GithubConnectRequest.java` | `integration.dto` | OAuth code from GitHub OAuth flow |
| `GithubSyncResponse.java` | `integration.dto` | Synced repos, languages, suggested skills |

**Implementation**:
1. User clicks "Connect GitHub" in UI → redirect to GitHub OAuth
2. GitHub redirects back with code → POST `/integrations/github/connect` with code
3. Backend exchanges code for access token via GitHub API (`POST https://github.com/login/oauth/access/token`)
4. Store token in `integrations` table (encrypted)
5. `sync()` calls GitHub API: `GET /user/repos`, extract top languages and contribution stats
6. Suggest skills based on detected languages (map GitHub language → SynapseGraph skill taxonomy)
7. Developer approves suggested skills → added to profile
8. Scheduled weekly sync (Spring `@Scheduled`)

**New DB migration** (V14):
```sql
CREATE TABLE integrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    provider VARCHAR(50) NOT NULL,        -- 'github', 'jira', 'slack'
    access_token TEXT,                      -- encrypted
    refresh_token TEXT,
    metadata JSONB NULL,                   -- provider-specific data
    connected BOOLEAN NOT NULL DEFAULT true,
    last_synced_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NULL,
    updated_by UUID NULL,
    version INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uq_integrations_user_provider UNIQUE (user_id, provider),
    CONSTRAINT fk_integrations_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
```

**pom.xml dependencies to add**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>
```
(WebClient for non-blocking GitHub API calls — or use existing RestClient)

**GitHub OAuth config** (application.yml):
```yaml
integration:
  github:
    client-id: ${GITHUB_CLIENT_ID:}
    client-secret: ${GITHUB_CLIENT_SECRET:}
    redirect-uri: ${GITHUB_REDIRECT_URI:http://localhost:3000/settings/integrations/github/callback}
```

**Estimated effort**: 5 hours

### 4.3 Jira Integration (SG-601)

#### Backend

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `JiraIntegrationService.java` | `integration.service` | Jira OAuth + task sync |
| `JiraConnectRequest.java` | `integration.dto` | Jira server URL + API token |
| `JiraSyncResponse.java` | `integration.dto` | Synced issues count, mapped tasks |

**Implementation**:
1. Manager connects Jira: provides Jira server URL + API token (or OAuth)
2. Store credentials in `integrations` table
3. `sync()` calls Jira REST API: `GET /rest/api/3/search?jql=project=PROJECT_KEY`
4. Map Jira issues to SynapseGraph tasks (title → title, description → description, labels → skills)
5. Import as new tasks with status OPEN
6. Bidirectional sync: assignment status changes push back to Jira (transition issue)
7. Store Jira issue key on task (add `external_ref` column — new migration V15)

**New DB migration** (V15):
```sql
ALTER TABLE tasks ADD COLUMN external_ref VARCHAR(200) NULL;
ALTER TABLE tasks ADD COLUMN external_source VARCHAR(50) NULL;
```

**Estimated effort**: 5 hours

### 4.4 Slack Integration (SG-602)

#### Backend

**Files to create**:

| File | Package | Description |
|------|---------|-------------|
| `SlackIntegrationService.java` | `integration.service` | Slack webhook + notification sending |
| `SlackConnectRequest.java` | `integration.dto` | Slack webhook URL or bot token |

**Implementation**:
1. Admin configures Slack webhook URL in settings
2. Store in `integrations` table with `provider='slack'`
3. When a notification is created (via `NotificationService.createNotification()`), if Slack integration is configured, also send to Slack
4. Use Slack Incoming Webhooks: POST JSON to webhook URL
5. Configurable per notification type (admin selects which types go to Slack)

**Integration with NotificationService**:
- Add `SlackIntegrationService` as optional dependency in `NotificationService`
- After creating in-app + email notification, check if Slack is connected
- If yes, format notification as Slack message and POST to webhook

**Estimated effort**: 3 hours

### 4.5 Integration Tests (SG-603)

**Files to create**:

| File | Description |
|------|-------------|
| `GithubIntegrationServiceTest.java` | Test OAuth flow (mocked), sync (mocked API responses) |
| `JiraIntegrationServiceTest.java` | Test connect, sync (mocked Jira API) |
| `SlackIntegrationServiceTest.java` | Test webhook sending (mocked HTTP) |

**Estimated effort**: 3 hours

### 4.6 Frontend — Integration Settings Page (SG-604)

**Files to create**:

| File | Description |
|------|-------------|
| `src/lib/api/integration.ts` | Typed API functions for all integration endpoints |
| `src/app/(dashboard)/settings/integrations/page.tsx` | Integration settings page with connect/disconnect buttons per provider |
| `src/components/integration/IntegrationCard.tsx` | Card showing integration status (connected/not), last sync, sync button |

**Page layout**:
1. Page header: "Integrations"
2. GitHub card: connect button or connected status + "Sync Now" + "Disconnect"
3. Jira card: connect form (server URL + token) or connected status
4. Slack card: webhook URL input + connect button
5. Each card shows integration-specific info (e.g., GitHub: repos synced, languages detected)

**Estimated effort**: 3 hours

### 4.7 Sprint 8 Execution Order

```mermaid
gantt
    title Sprint 8 — External Integrations
    dateFormat X
    axisFormat Day %s

    section Backend
    SG-600 GitHub backend: entity, OAuth, sync :d1, 0, 1
    SG-601 Jira backend: connect, sync, bidirectional :d2, after d1, 1
    SG-602 Slack backend: webhook integration :d3, after d2, 1

    section Frontend & Tests
    SG-604 Frontend integration settings page :d4, after d3, 1
    SG-603 Tests for all integrations :d5, after d4, 1
```

**Dependencies**:
- SG-602 depends on SG-501 (NotificationService) for integration
- SG-604 depends on SG-600, SG-601, SG-602 (needs all APIs)
- SG-603 depends on SG-600, SG-601, SG-602

---

## 5. Post-Sprint 8: MVP Complete Checklist

After Sprint 8, the MVP is feature-complete. Before release:

| Item | Description | Effort |
|------|-------------|--------|
| Docker Compose verification | Full stack runs with `docker compose up -d` | 2h |
| End-to-end smoke test | Register → Verify → Login → Create Profile → Create Task → Get Recommendations → Assign → Accept → Complete | 3h |
| API documentation | Verify OpenAPI spec is complete and accurate | 2h |
| Performance baseline | Verify API response times meet NFR targets | 2h |
| Security review | Verify RBAC on all endpoints, input validation, no PII in logs | 3h |
| README update | Update with final setup instructions, features list, screenshots | 1h |
| Deployment guide | Write production Kubernetes deployment guide | 3h |
| User guide | Write end-user documentation for managers and developers | 3h |

**Total post-Sprint 8 effort**: ~19 hours

---

## 6. File Summary

### New Backend Files (Sprint 7)

| # | File | Package |
|---|------|---------|
| 1 | `NotificationType.java` | `notification.domain` |
| 2 | `Notification.java` | `notification.domain` |
| 3 | `NotificationPreference.java` | `notification.domain` |
| 4 | `NotificationRepository.java` | `notification.repository` |
| 5 | `NotificationPreferenceRepository.java` | `notification.repository` |
| 6 | `NotificationService.java` | `notification.service` |
| 7 | `EmailService.java` | `notification.service` |
| 8 | `EmailNotificationService.java` | `notification.service` |
| 9 | `NotificationController.java` | `notification.controller` |
| 10 | `NotificationResponse.java` | `notification.dto` |
| 11 | `NotificationPreferenceResponse.java` | `notification.dto` |
| 12 | `NotificationPreferenceRequest.java` | `notification.dto` |
| 13 | `OrgAnalyticsService.java` | `analytics.service` |
| 14 | `OrgAnalyticsResponse.java` | `analytics.dto` |
| 15 | `SkillGapItem.java` | `analytics.dto` |
| 16 | `UtilizationTrendItem.java` | `analytics.dto` |
| 17 | `RecommendationEffectivenessResponse.java` | `analytics.dto` |
| 18 | `NotificationServiceTest.java` | `notification.service` (test) |
| 19 | `EmailNotificationServiceTest.java` | `notification.service` (test) |
| 20 | `OrgAnalyticsServiceTest.java` | `analytics.service` (test) |

### Modified Backend Files (Sprint 7)

| # | File | Changes |
|---|------|---------|
| 1 | `AssignmentService.java` | Add NotificationService injection + trigger calls |
| 2 | `RecommendationService.java` | Add NotificationService injection + trigger call |
| 3 | `TeamAnalyticsService.java` | Replace stubs with real data, add effectiveness |
| 4 | `AnalyticsController.java` | Add 4 new endpoints (org, skill-gaps, utilization, me) |
| 5 | `pom.xml` | Add spring-boot-starter-mail dependency |
| 6 | `application.yml` | Add mail config |

### New Frontend Files (Sprint 7)

| # | File |
|---|------|
| 1 | `src/lib/api/notification.ts` |
| 2 | `src/components/notification/NotificationBell.tsx` |
| 3 | `src/components/notification/NotificationItem.tsx` |
| 4 | `src/app/(dashboard)/notifications/page.tsx` |
| 5 | `src/app/(dashboard)/notifications/preferences/page.tsx` |
| 6 | `src/components/notification/NotificationPreferencesForm.tsx` |
| 7 | `src/app/(dashboard)/analytics/page.tsx` |
| 8 | `src/components/analytics/RecommendationEffectivenessChart.tsx` |
| 9 | `src/components/analytics/AssignmentHistoryChart.tsx` |
| 10 | `src/app/(dashboard)/analytics/org/page.tsx` |
| 11 | `src/components/analytics/SkillGapChart.tsx` |
| 12 | `src/components/analytics/UtilizationTrendChart.tsx` |
| 13 | `src/components/analytics/RoleDistributionChart.tsx` |

### New Backend Files (Sprint 8)

| # | File | Package |
|---|------|---------|
| 1 | `Integration.java` | `integration.domain` |
| 2 | `IntegrationRepository.java` | `integration.repository` |
| 3 | `GithubIntegrationService.java` | `integration.service` |
| 4 | `JiraIntegrationService.java` | `integration.service` |
| 5 | `SlackIntegrationService.java` | `integration.service` |
| 6 | `IntegrationController.java` | `integration.controller` |
| 7 | `IntegrationResponse.java` | `integration.dto` |
| 8 | `GithubConnectRequest.java` | `integration.dto` |
| 9 | `JiraConnectRequest.java` | `integration.dto` |
| 10 | `SlackConnectRequest.java` | `integration.dto` |
| 11 | `GithubSyncResponse.java` | `integration.dto` |
| 12 | `JiraSyncResponse.java` | `integration.dto` |
| 13 | `V14__create_integrations.sql` | `db/migration` |
| 14 | `V15__add_external_ref_to_tasks.sql` | `db/migration` |

### New Frontend Files (Sprint 8)

| # | File |
|---|------|
| 1 | `src/lib/api/integration.ts` |
| 2 | `src/app/(dashboard)/settings/integrations/page.tsx` |
| 3 | `src/components/integration/IntegrationCard.tsx` |

---

## 7. Risk Analysis

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Email service misconfigured in Docker | Medium | Low | MailHog is no-auth; verify in docker-compose |
| Notification triggers slow down assignment flow | Low | Medium | Non-blocking calls; wrapped in try-catch |
| GitHub OAuth requires external callback URL | Medium | Medium | Use localhost redirect for dev; document production setup |
| Jira API version differences | Medium | Medium | Use Jira REST API v3; test with Jira Cloud |
| Analytics queries slow with large datasets | Low | Medium | Add DB indexes (already in V11); paginate results |
| Slack webhook rate limits | Low | Low | Batch notifications; respect 1 message/second limit |

---

## 8. Definition of Done

Each task is considered complete when:

- [ ] Code written following coding standards (constructor injection, records for DTOs, SLF4J logging)
- [ ] Unit tests written and passing (> 80% coverage for new code)
- [ ] `@PreAuthorize` on all new endpoints
- [ ] OpenAPI annotations present on all new controller methods
- [ ] Error handling follows RFC 7807 format (handled by GlobalExceptionHandler)
- [ ] Frontend uses SWR for data fetching, RHF + Zod for forms
- [ ] Toast notifications for all user actions
- [ ] Loading and error states for all data views
- [ ] Task backlog updated with status change
- [ ] Change log entry added

---

*This implementation plan is the source of truth for remaining development. Any deviations must be documented as ADRs and reflected in this plan.*
