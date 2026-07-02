# Database Design

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |
| Database      | PostgreSQL 16  |

---

## 1. Design Conventions

### 1.1 Naming Conventions

| Element              | Convention   | Example              |
|----------------------|--------------|----------------------|
| Table names          | snake_case, plural | `users`, `developer_skills` |
| Column names         | snake_case   | `created_at`, `first_name` |
| Primary keys         | `id` (UUID)  | `id UUID DEFAULT gen_random_uuid()` |
| Foreign keys         | `{table_singular}_id` | `user_id`, `profile_id` |
| Join tables          | `{table1}_{table2}` | `user_roles` |
| Indexes              | `idx_{table}_{columns}` | `idx_users_email` |
| Unique constraints   | `uq_{table}_{columns}` | `uq_users_email` |
| Foreign key constraints | `fk_{table}_{column}` | `fk_profiles_user_id` |
| Check constraints    | `ck_{table}_{condition}` | `ck_bandwidth_range` |

### 1.2 Common Columns

Every table includes:

| Column         | Type        | Default | Description                    |
|----------------|-------------|---------|--------------------------------|
| `id`           | UUID        | gen_random_uuid() | Primary key          |
| `created_at`   | TIMESTAMPTZ | now()   | Record creation timestamp (UTC)|
| `updated_at`   | TIMESTAMPTZ | now()   | Last update timestamp (UTC)    |
| `created_by`   | UUID        | NULL    | Actor who created the record   |
| `updated_by`   | UUID        | NULL    | Actor who last updated         |
| `version`      | INTEGER     | 0       | Optimistic locking version     |
| `deleted`       | BOOLEAN     | false   | Soft delete flag               |

### 1.3 Data Types

| Data Type      | Usage |
|----------------|-------|
| UUID           | All primary and foreign keys |
| TIMESTAMPTZ    | All timestamps (stored in UTC) |
| VARCHAR(n)     | Bounded strings (names, titles) |
| TEXT           | Unbounded strings (descriptions, bios) |
| INTEGER        | Counts, ratings, version numbers |
| NUMERIC(5,2)   | Scores, percentages, weights |
| BOOLEAN        | Flags |
| JSONB          | Flexible/extension data, audit diffs |
| ENUM           | Status fields with known values |
| BYTEA          | Encrypted sensitive data (future) |

---

## 2. Entity Relationship Diagram (ERD)

```
┌───────────────────┐       ┌───────────────────┐
│      users         │       │      roles        │
│───────────────────│       │───────────────────│
│ id (PK)            │       │ id (PK)            │
│ email              │       │ name               │
│ password_hash      │       │ description        │
│ first_name         │       └────────┬──────────┘
│ last_name          │                │
│ status             │    ┌───────────┴──────────┐
│ email_verified_at  │    │    user_roles         │
│ locked_until       │    │───────────────────────│
│ last_login_at      │    │ user_id (FK)          │
│ …                  │    │ role_id (FK)          │
└────────┬──────────┘    └───────────────────────┘
         │ 1:1
         ▼
┌───────────────────┐
│     profiles       │
│───────────────────│
│ id (PK)            │
│ user_id (FK)       │
│ title              │
│ bio                │
│ location           │
│ timezone           │
│ avatar_url         │
│ linkedin_url       │
│ github_username   │
│ completeness_pct  │
│ …                  │
└──┬──────┬──────┬──┘
   │      │      │
   │ 1:N  │ 1:N  │ 1:N
   ▼      ▼      ▼
┌──────┐ ┌──────────────────┐ ┌──────────────────┐
│dev_  │ │ developer_skills  │ │ developer_       │
│skills│ │───────────────────│ │ interests        │
│      │ │ id (PK)           │ │───────────────────│
│      │ │ profile_id (FK)   │ │ id (PK)           │
│      │ │ skill_id (FK)     │ │ profile_id (FK)   │
│      │ │ proficiency       │ │ interest_id (FK) │
│      │ │ years_experience  │ └──────────────────┘
│      │ │ last_used_at      │
│      │ └──────────────────┘
│      │
│      │ 1:N
│      ▼
│ ┌──────────────────┐       ┌──────────────────┐
│ │     projects     │       │  career_goals    │
│ │───────────────────│       │───────────────────│
│ │ id (PK)           │       │ id (PK)           │
│ │ profile_id (FK)   │       │ profile_id (FK)   │
│ │ name              │       │ target_role       │
│ │ description       │       │ desired_skills     │
│ │ role              │       │ growth_areas      │
│ │ start_date        │       │ notes             │
│ │ end_date          │       └──────────────────┘
│ │ outcome           │
│ └──┬───────────────┘
│    │ N:N
│    ▼
│ ┌──────────────────┐
│ │ project_techno-  │
│ │    logies        │
│ │───────────────────│
│ │ project_id (FK)  │
│ │ skill_id (FK)    │
│ └──────────────────┘
│
│ 1:1
▼
┌──────────────────┐
│   bandwidths      │
│───────────────────│
│ id (PK)           │
│ profile_id (FK)   │
│ current_pct       │
│ auto_calculated   │
│ last_updated_at   │
└──┬───────────────┘
   │ 1:N
   ▼
┌──────────────────┐
│ availability_     │
│    windows        │
│───────────────────│
│ id (PK)           │
│ profile_id (FK)   │
│ start_date        │
│ end_date          │
│ reason            │
└──────────────────┘


┌──────────────────┐       ┌──────────────────┐
│     tasks         │       │  skills          │
│───────────────────│       │───────────────────│
│ id (PK)           │       │ id (PK)           │
│ title             │       │ name              │
│ description       │       │ category          │
│ domain            │       │ description       │
│ complexity        │       └────────┬──────────┘
│ status            │                │
│ created_by (FK)   │                │
│ start_date        │       ┌────────┴──────────┐
│ deadline          │       │ task_requirements │
│ …                  │       │───────────────────│
└──┬───────────────┘       │ id (PK)           │
   │ 1:N                    │ task_id (FK)      │
   ▼                        │ skill_id (FK)     │
┌──────────────────┐       │ min_proficiency  │
│ recommendations  │       │ weight            │
│───────────────────│       └──────────────────┘
│ id (PK)           │
│ task_id (FK)      │
│ developer_id (FK)│
│ rank              │
│ composite_score   │
│ confidence        │
│ explanation       │
│ …                  │
└──┬───────────────┘
   │ 1:N
   ▼
┌──────────────────┐       ┌──────────────────┐
│ rec_dimension_   │       │ rec_feedback     │
│    scores        │       │───────────────────│
│───────────────────│       │ id (PK)           │
│ id (PK)           │       │ recommendation_id│
│ recommendation_id│       │ feedback_type     │
│ dimension         │       │ reason            │
│ score             │       │ override_dev_id   │
│ weight            │       │ created_by (FK)   │
└──────────────────┘       └──────────────────┘


┌──────────────────┐
│   assignments     │
│───────────────────│
│ id (PK)           │
│ task_id (FK)      │
│ developer_id (FK) │
│ manager_id (FK)   │
│ status            │
│ allocation_pct    │
│ message           │
│ decline_reason    │
│ outcome_summary   │
│ performance_rating│
│ assigned_at       │
│ accepted_at       │
│ completed_at      │
└──────────────────┘


┌──────────────────┐       ┌──────────────────┐
│ notifications     │       │  audit_logs      │
│───────────────────│       │───────────────────│
│ id (PK)           │       │ id (PK)           │
│ user_id (FK)      │       │ actor_id (FK)     │
│ type              │       │ action            │
│ title             │       │ entity_type       │
│ message           │       │ entity_id         │
│ read              │       │ before_data       │
│ read_at           │       │ after_data        │
│ metadata          │       │ ip_address        │
└──────────────────┘       │ user_agent        │
                            └──────────────────┘

┌──────────────────┐       ┌──────────────────┐
│notification_pref │       │     interests     │
│───────────────────│       │───────────────────│
│ id (PK)           │       │ id (PK)           │
│ user_id (FK)      │       │ name              │
│ type              │       │ category          │
│ in_app_enabled    │       └──────────────────┘
│ email_enabled     │
│ dnd_start         │
│ dnd_end           │
└──────────────────┘
```

---

## 3. Table Definitions

### 3.1 Identity & Access

#### `users`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK, DEFAULT gen_random_uuid() | Unique identifier |
| email | VARCHAR(255) | UNIQUE NOT NULL, LOWER | Email address |
| password_hash | VARCHAR(255) | NOT NULL | Bcrypt hash |
| first_name | VARCHAR(100) | NOT NULL | First name |
| last_name | VARCHAR(100) | NOT NULL | Last name |
| status | VARCHAR(30) | NOT NULL DEFAULT 'PENDING_VERIFICATION' | Account status enum |
| email_verified_at | TIMESTAMPTZ | NULL | Email verification timestamp |
| email_verification_token | VARCHAR(255) | NULL | Single-use verification token |
| email_verification_expires_at | TIMESTAMPTZ | NULL | Token expiry |
| password_reset_token | VARCHAR(255) | NULL | Single-use reset token |
| password_reset_expires_at | TIMESTAMPTZ | NULL | Reset token expiry |
| locked_until | TIMESTAMPTZ | NULL | Account lockout expiry |
| failed_login_attempts | INTEGER | NOT NULL DEFAULT 0 | Consecutive failed logins |
| last_login_at | TIMESTAMPTZ | NULL | Last successful login |
| last_login_ip | VARCHAR(45) | NULL | Last login IP address |
| … common columns | | | |

**Indexes**: `idx_users_email` (unique), `idx_users_status`

**Enums**:
- `status`: PENDING_VERIFICATION, ACTIVE, SUSPENDED, DELETED

#### `roles`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | Unique identifier |
| name | VARCHAR(50) | UNIQUE NOT NULL | Role name |
| description | VARCHAR(255) | NULL | Role description |

**Seed data**: DEVELOPER, MANAGER, ADMIN

#### `user_roles`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| user_id | UUID | FK → users.id, NOT NULL | |
| role_id | UUID | FK → roles.id, NOT NULL | |
| assigned_at | TIMESTAMPTZ | NOT NULL DEFAULT now() | |

**PK**: composite (user_id, role_id)

---

### 3.2 Profile

#### `profiles`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| user_id | UUID | FK → users.id, UNIQUE NOT NULL | 1:1 with user |
| title | VARCHAR(200) | NULL | Professional title |
| bio | TEXT | NULL | Professional bio |
| location | VARCHAR(100) | NULL | Geographic location |
| timezone | VARCHAR(50) | NULL DEFAULT 'UTC' | IANA timezone |
| avatar_url | VARCHAR(500) | NULL | Avatar image URL |
| linkedin_url | VARCHAR(500) | NULL | LinkedIn profile URL |
| github_username | VARCHAR(100) | NULL | GitHub username |
| completeness_pct | NUMERIC(5,2) | NOT NULL DEFAULT 0.00 | Profile completeness score 0-100 |
| … common columns | | | |

**Indexes**: `idx_profiles_user_id` (unique)

#### `skills`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| name | VARCHAR(100) | UNIQUE NOT NULL | Skill name |
| category | VARCHAR(100) | NULL | Skill category (e.g., "Backend", "Frontend") |
| description | TEXT | NULL | Skill description |
| is_custom | BOOLEAN | NOT NULL DEFAULT false | Custom-added (vs taxonomy) |
| approved_by | UUID | FK → users.id, NULL | Admin who approved custom skill |
| … common columns | | | |

**Indexes**: `idx_skills_name` (unique), `idx_skills_category`

#### `developer_skills`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, NOT NULL | |
| skill_id | UUID | FK → skills.id, NOT NULL | |
| proficiency | VARCHAR(20) | NOT NULL | Proficiency enum |
| years_experience | NUMERIC(4,1) | NULL | Years of experience |
| last_used_at | DATE | NULL | Last used date |
| … common columns | | | |

**Constraints**: `uq_developer_skills_profile_skill` (profile_id, skill_id) unique

**Enums**:
- `proficiency`: BEGINNER, INTERMEDIATE, ADVANCED, EXPERT

#### `interests`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| name | VARCHAR(100) | UNIQUE NOT NULL | Interest name |
| category | VARCHAR(100) | NULL | Interest category |
| description | TEXT | NULL | |
| is_custom | BOOLEAN | NOT NULL DEFAULT false | |
| approved_by | UUID | FK → users.id, NULL | |
| … common columns | | | |

#### `developer_interests`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, NOT NULL | |
| interest_id | UUID | FK → interests.id, NOT NULL | |
| … common columns | | | |

**Constraints**: `uq_developer_interests_profile_interest` (profile_id, interest_id) unique

#### `projects`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, NOT NULL | |
| name | VARCHAR(200) | NOT NULL | Project name |
| description | TEXT | NULL | Project description |
| role | VARCHAR(100) | NULL | Developer's role |
| start_date | DATE | NOT NULL | Project start date |
| end_date | DATE | NULL | End date (NULL = ongoing) |
| outcome | TEXT | NULL | Outcome/impact |
| … common columns | | | |

#### `project_technologies`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| project_id | UUID | FK → projects.id, NOT NULL | |
| skill_id | UUID | FK → skills.id, NOT NULL | |

**PK**: composite (project_id, skill_id)

#### `career_goals`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, NOT NULL | |
| target_role | VARCHAR(100) | NULL | Desired role |
| desired_skills | JSONB | NULL | Array of skill names to learn |
| growth_areas | JSONB | NULL | Array of growth areas |
| notes | TEXT | NULL | Free-text notes |
| … common columns | | | |

#### `bandwidths`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, UNIQUE NOT NULL | 1:1 with profile |
| current_pct | NUMERIC(5,2) | NOT NULL DEFAULT 100.00 | Available capacity 0-100 |
| auto_calculated | BOOLEAN | NOT NULL DEFAULT true | Auto from assignments |
| manually_overridden | BOOLEAN | NOT NULL DEFAULT false | Manual override flag |
| last_calculated_at | TIMESTAMPTZ | NULL | Last auto-calculation time |
| … common columns | | | |

**Constraints**: `ck_bandwidth_range` CHECK (current_pct >= 0 AND current_pct <= 100)

#### `availability_windows`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| profile_id | UUID | FK → profiles.id, NOT NULL | |
| start_date | DATE | NOT NULL | Unavailable from |
| end_date | DATE | NOT NULL | Unavailable until |
| reason | VARCHAR(255) | NULL | Reason for unavailability |
| … common columns | | | |

**Constraints**: `ck_availability_date_order` CHECK (end_date >= start_date)

---

### 3.3 Talent Matching

#### `tasks`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| title | VARCHAR(200) | NOT NULL | Task title |
| description | TEXT | NOT NULL | Task description |
| domain | VARCHAR(100) | NULL | Task domain (e.g., "Backend", "DevOps") |
| complexity | VARCHAR(10) | NOT NULL DEFAULT 'MEDIUM' | Complexity enum |
| status | VARCHAR(20) | NOT NULL DEFAULT 'OPEN' | Task status enum |
| created_by | UUID | FK → users.id, NOT NULL | Manager who created |
| start_date | DATE | NULL | Expected start |
| deadline | DATE | NULL | Task deadline |
| estimated_duration_days | INTEGER | NULL | Estimated duration |
| assigned_to | UUID | FK → users.id, NULL | Assigned developer |
| … common columns | | | |

**Indexes**: `idx_tasks_status`, `idx_tasks_created_by`, `idx_tasks_assigned_to`

**Enums**:
- `complexity`: LOW, MEDIUM, HIGH
- `status`: OPEN, RECOMMENDATIONS_GENERATED, ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED

#### `task_requirements`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| task_id | UUID | FK → tasks.id, NOT NULL | |
| skill_id | UUID | FK → skills.id, NOT NULL | |
| min_proficiency | VARCHAR(20) | NOT NULL | Minimum proficiency enum |
| weight | NUMERIC(3,2) | NOT NULL DEFAULT 1.00 | Skill weight (0.01-1.00) |
| … common columns | | | |

**Constraints**: `uq_task_requirements_task_skill` (task_id, skill_id) unique, `ck_weight_range` CHECK (weight > 0 AND weight <= 1)

#### `recommendations`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| task_id | UUID | FK → tasks.id, NOT NULL | |
| developer_id | UUID | FK → users.id, NOT NULL | |
| rank | INTEGER | NOT NULL | Rank position (1 = best) |
| composite_score | NUMERIC(5,2) | NOT NULL | Composite score 0-100 |
| confidence | VARCHAR(10) | NOT NULL | Confidence enum |
| explanation | TEXT | NULL | LLM-generated explanation |
| potential_concerns | TEXT | NULL | LLM-generated concerns |
| status | VARCHAR(20) | NOT NULL DEFAULT 'GENERATED' | Recommendation status |
| snapshot | JSONB | NULL | Developer profile snapshot at generation time |
| generated_at | TIMESTAMPTZ | NOT NULL DEFAULT now() | Generation timestamp |
| … common columns | | | |

**Indexes**: `idx_recommendations_task_id`, `idx_recommendations_developer_id`

**Enums**:
- `confidence`: LOW, MEDIUM, HIGH
- `status`: GENERATED, SHORTLISTED, ACCEPTED, REJECTED, OVERRIDDEN, EXPIRED

#### `recommendation_dimension_scores`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| recommendation_id | UUID | FK → recommendations.id, NOT NULL | |
| dimension | VARCHAR(50) | NOT NULL | Dimension name |
| score | NUMERIC(5,2) | NOT NULL | Score 0-100 |
| weight | NUMERIC(3,2) | NOT NULL | Applied weight |
| … common columns | | | |

**Constraints**: `uq_rec_dim_rec_dimension` (recommendation_id, dimension) unique

#### `recommendation_feedback`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| recommendation_id | UUID | FK → recommendations.id, NOT NULL | |
| feedback_type | VARCHAR(20) | NOT NULL | Feedback enum |
| reason | TEXT | NULL | Reason text |
| override_developer_id | UUID | FK → users.id, NULL | Chosen developer if overridden |
| created_by | UUID | FK → users.id, NOT NULL | Manager who gave feedback |
| … common columns | | | |

**Enums**:
- `feedback_type`: ACCEPTED, REJECTED, OVERRIDDEN

#### `assignments`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| task_id | UUID | FK → tasks.id, NOT NULL | |
| developer_id | UUID | FK → users.id, NOT NULL | Assigned developer |
| manager_id | UUID | FK → users.id, NOT NULL | Assigning manager |
| status | VARCHAR(20) | NOT NULL DEFAULT 'PENDING' | Assignment status enum |
| allocation_pct | NUMERIC(5,2) | NOT NULL DEFAULT 100.00 | Allocation percentage |
| message | TEXT | NULL | Manager's message to developer |
| decline_reason | TEXT | NULL | Developer's decline reason |
| outcome_summary | TEXT | NULL | Completion summary |
| performance_rating | INTEGER | NULL | 1-5 rating (manager) |
| assigned_at | TIMESTAMPTZ | NOT NULL DEFAULT now() | Assignment created |
| accepted_at | TIMESTAMPTZ | NULL | Developer accepted |
| declined_at | TIMESTAMPTZ | NULL | Developer declined |
| completed_at | TIMESTAMPTZ | NULL | Assignment completed |
| cancelled_at | TIMESTAMPTZ | NULL | Assignment cancelled |
| … common columns | | | |

**Constraints**: `ck_allocation_range` CHECK (allocation_pct > 0 AND allocation_pct <= 100), `ck_rating_range` CHECK (performance_rating IS NULL OR (performance_rating >= 1 AND performance_rating <= 5))

**Indexes**: `idx_assignments_task_id`, `idx_assignments_developer_id`, `idx_assignments_status`

**Enums**:
- `status`: PENDING, ACCEPTED, DECLINED, IN_PROGRESS, COMPLETED, CANCELLED

---

### 3.4 Notification

#### `notifications`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| user_id | UUID | FK → users.id, NOT NULL | Recipient |
| type | VARCHAR(50) | NOT NULL | Notification type enum |
| title | VARCHAR(200) | NOT NULL | Title |
| message | TEXT | NOT NULL | Message body |
| read | BOOLEAN | NOT NULL DEFAULT false | Read status |
| read_at | TIMESTAMPTZ | NULL | Read timestamp |
| metadata | JSONB | NULL | Additional context |
| archived | BOOLEAN | NOT NULL DEFAULT false | Archived status |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() | |

**Indexes**: `idx_notifications_user_id`, `idx_notifications_user_read` (user_id, read)

**Enums**:
- `type`: ASSIGNMENT_REQUEST, ASSIGNMENT_ACCEPTED, ASSIGNMENT_DECLINED, ASSIGNMENT_COMPLETED, ASSIGNMENT_CANCELLED, RECOMMENDATION_READY, TASK_STATUS_CHANGED, PROFILE_UPDATE_SUGGESTION, ROLE_CHANGED

#### `notification_preferences`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| user_id | UUID | FK → users.id, NOT NULL | |
| type | VARCHAR(50) | NOT NULL | Notification type |
| in_app_enabled | BOOLEAN | NOT NULL DEFAULT true | In-app toggle |
| email_enabled | BOOLEAN | NOT NULL DEFAULT true | Email toggle |
| dnd_start | TIME | NULL | DND window start |
| dnd_end | TIME | NULL | DND window end |
| … common columns | | | |

**Constraints**: `uq_notif_pref_user_type` (user_id, type) unique

---

### 3.5 Audit

#### `audit_logs`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| actor_id | UUID | FK → users.id, NULL | Who performed the action |
| action | VARCHAR(50) | NOT NULL | Action type (CREATE, UPDATE, DELETE, LOGIN, etc.) |
| entity_type | VARCHAR(50) | NOT NULL | Entity name |
| entity_id | UUID | NULL | Entity ID |
| before_data | JSONB | NULL | State before change |
| after_data | JSONB | NULL | State after change |
| ip_address | VARCHAR(45) | NULL | Request IP |
| user_agent | TEXT | NULL | Request user agent |
| correlation_id | VARCHAR(100) | NULL | Request correlation ID |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() | |

**Indexes**: `idx_audit_logs_actor_id`, `idx_audit_logs_entity`, `idx_audit_logs_created_at`

**Note**: This table is append-only. No UPDATE or DELETE operations are permitted (enforced at application level).

---

### 3.6 Organization Settings

#### `org_settings`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | UUID | PK | |
| key | VARCHAR(100) | UNIQUE NOT NULL | Setting key |
| value | JSONB | NOT NULL | Setting value |
| description | VARCHAR(255) | NULL | Setting description |
| updated_by | UUID | FK → users.id, NULL | |
| … common columns | | | |

**Seed data**: Recommendation weight configuration (`rec_weights`), notification defaults, feature flags.

---

## 4. Indexing Strategy

### 4.1 Primary Indexes

All tables have a primary key index on `id` (B-tree, UUID).

### 4.2 Foreign Key Indexes

All foreign key columns are indexed to prevent sequential scans on joins:

- `idx_profiles_user_id` on `profiles(user_id)`
- `idx_developer_skills_profile_id` on `developer_skills(profile_id)`
- `idx_developer_skills_skill_id` on `developer_skills(skill_id)`
- `idx_recommendations_task_id` on `recommendations(task_id)`
- `idx_recommendations_developer_id` on `recommendations(developer_id)`
- `idx_assignments_task_id` on `assignments(task_id)`
- `idx_assignments_developer_id` on `assignments(developer_id)`
- `idx_notifications_user_id` on `notifications(user_id)`
- `idx_audit_logs_actor_id` on `audit_logs(actor_id)`

### 4.3 Composite Indexes

| Index | Table | Columns | Purpose |
|-------|-------|---------|---------|
| `idx_notifications_user_read` | notifications | (user_id, read) | Fetch unread notifications |
| `idx_assignments_dev_status` | assignments | (developer_id, status) | Fetch active assignments per developer |
| `idx_tasks_status_created_by` | tasks | (status, created_by) | Manager task dashboard queries |
| `idx_audit_logs_entity_date` | audit_logs | (entity_type, entity_id, created_at) | Entity audit history |

### 4.4 Partial Indexes

| Index | Table | Condition | Purpose |
|-------|-------|-----------|---------|
| `idx_notifications_unread` | notifications | WHERE read = false | Fast unread count |
| `idx_tasks_open` | tasks | WHERE status = 'OPEN' | Open task queries |
| `idx_assignments_active` | assignments | WHERE status IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS') | Active assignment queries |

---

## 5. Migration Strategy

### 5.1 Flyway Migration Files

```
database/migrations/
├── V1__create_users_and_roles.sql
├── V2__create_profiles.sql
├── V3__create_skills_and_interests.sql
├── V4__create_projects.sql
├── V5__create_career_goals.sql
├── V6__create_bandwidth_and_availability.sql
├── V7__create_tasks_and_requirements.sql
├── V8__create_recommendations.sql
├── V9__create_assignments.sql
├── V10__create_notifications.sql
├── V11__create_audit_logs.sql
├── V12__create_org_settings.sql
└── V13__seed_initial_data.sql
```

### 5.2 Migration Rules

1. Never modify an applied migration. Create a new one.
2. Each migration must be idempotent (safe to re-run).
3. Destructive operations (DROP, ALTER COLUMN TYPE) require a dedicated migration with rollback plan.
4. Large table alterations must use online-safe patterns (add new column, backfill, swap).
5. Seed data migrations are separated from schema migrations.

---

## 6. Seed Data

### 6.1 Roles

| id | name | description |
|----|------|-------------|
| auto | DEVELOPER | Developer role with profile access |
| auto | MANAGER | Manager role with team and task management |
| auto | ADMIN | Admin role with full system access |

### 6.2 Initial Skills Taxonomy (sample)

| name | category |
|------|----------|
| Java | Backend |
| Spring Boot | Backend |
| Python | Backend |
| TypeScript | Frontend |
| React | Frontend |
| Next.js | Frontend |
| PostgreSQL | Database |
| Redis | Database |
| Docker | DevOps |
| Kubernetes | DevOps |
| AWS | Cloud |
| Azure | Cloud |
| Machine Learning | AI |
| Distributed Systems | Architecture |
| System Design | Architecture |

### 6.3 Initial Interests (sample)

| name | category |
|------|----------|
| Distributed Systems | Architecture |
| Machine Learning | AI |
| Open Source | Community |
| Developer Experience | Engineering |
| Performance Optimization | Engineering |
| Security | Engineering |

### 6.4 Default Recommendation Weights (org_settings)

```json
{
  "key": "rec_weights",
  "value": {
    "skillMatch": 0.40,
    "experienceRelevance": 0.20,
    "interestAlignment": 0.15,
    "bandwidthAvailability": 0.10,
    "careerGoalAlignment": 0.10,
    "historicalPerformance": 0.05
  }
}
```

---

## 7. Data Retention Policy

| Entity | Retention | Action |
|--------|-----------|--------|
| Users (deleted) | 90 days | Soft delete, then anonymize PII |
| Profiles (orphaned) | 90 days | Cascade soft delete |
| Audit logs | 1 year | Archive to cold storage |
| Notifications | 30 days (unread) | Auto-archive read after 30 days |
| Recommendations | 1 year | Archive after task completion |
| Recommendation feedback | Indefinite | Valuable for model improvement |

---

## 8. Backup Strategy

| Type | Frequency | Retention | Storage |
|------|-----------|-----------|--------|
| Full backup | Daily | 7 days | Object storage |
| Incremental | Every 6 hours | 3 days | Object storage |
| WAL archiving | Continuous | 7 days | Object storage |
| Point-in-time recovery | Up to 7 days | | |

---

*This document is updated whenever schema changes are made. All changes must correspond to a new Flyway migration and be reflected in the change log.*
