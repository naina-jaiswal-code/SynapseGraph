# Functional Requirements

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## FR-100: Authentication & Authorization

### FR-101: User Registration

**Description**: A new user can register for an account using email and password.

**Acceptance Criteria**:
- Email must be unique across the system.
- Password must meet complexity requirements (min 8 chars, 1 uppercase, 1 lowercase, 1 digit, 1 special char).
- Email verification link is sent upon registration.
- Account is created with `PENDING_VERIFICATION` status.
- User cannot log in until email is verified.
- Rate-limited to 5 registration attempts per IP per hour.

**Priority**: P0

### FR-102: User Login

**Description**: A verified user can log in with email and password to receive JWT access and refresh tokens.

**Acceptance Criteria**:
- Returns access token (15 min expiry) and refresh token (7 day expiry).
- Failed login attempts are rate-limited (5 per minute per account).
- Account is locked after 5 consecutive failed attempts (15 min lockout).
- Login is denied for `PENDING_VERIFICATION` accounts.
- Login event is audit-logged.

**Priority**: P0

### FR-103: Token Refresh

**Description**: A user can exchange a valid refresh token for a new access token.

**Acceptance Criteria**:
- Refresh token must be valid and not expired.
- Refresh token is rotated on each use (old token invalidated).
- If a refresh token is reused after rotation, all tokens for that user are revoked (token family compromise detection).
- Returns new access + refresh token pair.

**Priority**: P0

### FR-104: Password Reset

**Description**: A user can request a password reset via email and set a new password.

**Acceptance Criteria**:
- Reset link is sent to registered email with a single-use token (30 min expiry).
- Token is invalidated after use or expiry.
- New password must meet complexity requirements.
- All existing tokens for the user are revoked upon password change.
- Event is audit-logged.

**Priority**: P0

### FR-105: Email Verification

**Description**: A user can verify their email address using the verification link.

**Acceptance Criteria**:
- Verification token is single-use with 24h expiry.
- Account status changes from `PENDING_VERIFICATION` to `ACTIVE`.
- User can now log in.
- Token is invalidated after use.

**Priority**: P0

### FR-106: Role-Based Access Control (RBAC)

**Description**: The system enforces role-based authorization for all API operations.

**Acceptance Criteria**:
- Roles: `DEVELOPER`, `MANAGER`, `ADMIN`.
- Each API endpoint is protected by role-based permissions.
- A user can have one or more roles.
- Role assignments require `ADMIN` privilege.
- Permission checks are enforced at both API gateway and service layer.
- Unauthorized access attempts are audit-logged.

**Priority**: P0

### FR-107: Logout

**Description**: A user can log out, invalidating their current session.

**Acceptance Criteria**:
- Both access and refresh tokens are invalidated.
- Tokens are added to a revocation list (Redis) until natural expiry.
- Logout event is audit-logged.

**Priority**: P0

### FR-108: Account Lockout

**Description**: Accounts are temporarily locked after repeated failed login attempts.

**Acceptance Criteria**:
- After 5 consecutive failed attempts, account is locked for 15 minutes.
- Lockout is tracked in Redis with TTL.
- Locked accounts receive a specific error message.
- Successful login resets the failure counter.

**Priority**: P0

---

## FR-200: Developer Profile

### FR-201: Create Profile

**Description**: A developer can create their professional profile upon first login.

**Acceptance Criteria**:
- Profile is auto-created with default values upon registration.
- Required fields: full name, title, bio.
- Optional fields: location, timezone, avatar URL, LinkedIn, GitHub username.
- Profile completeness score is calculated and displayed.
- Profile is private to the developer, their managers, and admins.

**Priority**: P0

### FR-202: Update Profile

**Description**: A developer can update any field on their own profile.

**Acceptance Criteria**:
- All fields are editable.
- Changes are audit-logged with before/after values.
- Profile completeness score recalculates on update.
- Updated profile triggers AI recommendation score recalculation.

**Priority**: P0

### FR-203: View Profile

**Description**: A developer can view their own full profile; managers can view team member profiles.

**Acceptance Criteria**:
- Developers see their own complete profile.
- Managers see profiles of developers in their team.
- Admins see all profiles.
- Other developers cannot see another developer's full profile (privacy).
- Public-facing summary (name, title, skills) is visible to all authenticated users.

**Priority**: P0

### FR-204: Profile Completeness Score

**Description**: The system calculates and displays a profile completeness percentage.

**Acceptance Criteria**:
- Score is based on weighted field completion.
- Weights: bio (15%), skills (25%), interests (10%), experience (25%), availability (10%), career goals (15%).
- Score updates in real-time on profile changes.
- Score is visible to the developer and their manager.
- Low scores (< 50%) trigger AI-suggested updates.

**Priority**: P1

---

## FR-300: Skills & Interests

### FR-301: Add Skill

**Description**: A developer can add a skill to their profile with a self-assessed proficiency level.

**Acceptance Criteria**:
- Skill must be selected from the system taxonomy or custom-added (admin approval for custom).
- Proficiency levels: `BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`.
- Years of experience is optional.
- Last used date is optional.
- Duplicate skill additions are rejected.
- Adding a skill recalculates recommendation scores.

**Priority**: P0

### FR-302: Update Skill

**Description**: A developer can update the proficiency level or metadata of an existing skill.

**Acceptance Criteria**:
- Proficiency level, years of experience, and last-used date are editable.
- Changes are audit-logged.
- Recommendation scores recalculated on change.

**Priority**: P0

### FR-303: Remove Skill

**Description**: A developer can remove a skill from their profile.

**Acceptance Criteria**:
- Removal is confirmed before execution.
- Audit-logged.
- Recommendation scores recalculated.

**Priority**: P0

### FR-304: Manage Interests

**Description**: A developer can add and remove professional interests (e.g., "machine learning", "distributed systems").

**Acceptance Criteria**:
- Interests are selected from taxonomy or custom-added.
- A developer can have up to 20 interests.
- Changes trigger recommendation recalculation.

**Priority**: P0

### FR-305: Career Goals

**Description**: A developer can set career goals (e.g., "Become a tech lead", "Learn Rust").

**Acceptance Criteria**:
- Career goals include: target role, desired skills to learn, growth areas.
- Goals are free-text with optional structured tags.
- Goals factor into career goal alignment score in recommendations.

**Priority**: P1

---

## FR-400: Projects & Experience

### FR-401: Add Project Experience

**Description**: A developer can add a past or current project to their profile.

**Acceptance Criteria**:
- Fields: project name, description, role, start date, end date (optional for ongoing), technologies used, outcomes/impact.
- Technologies link to the skill taxonomy.
- Outcomes are free-text.
- Multiple projects supported.
- Projects factor into experience relevance score.

**Priority**: P0

### FR-402: Update Project Experience

**Description**: A developer can update project details.

**Acceptance Criteria**:
- All fields editable.
- Changes audit-logged.
- Recommendation scores recalculated.

**Priority**: P0

### FR-403: Remove Project Experience

**Description**: A developer can remove a project from their profile.

**Acceptance Criteria**:
- Confirmation required.
- Audit-logged.

**Priority**: P0

---

## FR-500: Bandwidth & Availability

### FR-501: Set Current Bandwidth

**Description**: A developer can set their current bandwidth (available capacity percentage).

**Acceptance Criteria**:
- Bandwidth is a percentage from 0% to 100%.
- 0% = fully allocated, 100% = fully available.
- Can be manually set or auto-calculated from active assignments (configurable).
- Bandwidth factors into availability score in recommendations.
- Bandwidth below 20% flags the developer as "low availability".

**Priority**: P0

### FR-502: Set Availability Windows

**Description**: A developer can set availability windows for upcoming periods.

**Acceptance Criteria**:
- Developer can specify date ranges when they are unavailable (e.g., PTO, sabbatical).
- Availability windows override bandwidth for the specified period.
- AI recommendations exclude developers in unavailable periods for the task timeline.

**Priority**: P0

### FR-503: Auto-Calculate Bandwidth

**Description**: The system can auto-calculate bandwidth from active assignments.

**Acceptance Criteria**:
- When enabled, bandwidth = 100% - sum of active assignment allocation percentages.
- Cannot go below 0%.
- Manual override is allowed but flagged.
- Recalculated when assignments change status.

**Priority**: P1

---

## FR-600: Task Management

### FR-601: Create Task

**Description**: A manager can create a task with required skills and parameters.

**Acceptance Criteria**:
- Fields: title, description, required skills (with minimum proficiency), domain, complexity (LOW/MEDIUM/HIGH), estimated duration, start date, deadline.
- Required skills must come from taxonomy.
- Task is created with `OPEN` status.
- Audit-logged.
- Task creation triggers AI recommendation generation (async).

**Priority**: P0

### FR-602: Update Task

**Description**: A manager can update task details.

**Acceptance Criteria**:
- All fields editable while task is in `OPEN` or `RECOMMENDATIONS_GENERATED` status.
- Changes to required skills trigger recommendation regeneration.
- Audit-logged.

**Priority**: P0

### FR-603: Cancel Task

**Description**: A manager can cancel an open task.

**Acceptance Criteria**:
- Task must be in `OPEN` or `RECOMMENDATIONS_GENERATED` status.
- Cancellation requires a reason.
- Status changes to `CANCELLED`.
- Any pending assignment requests are voided.
- Audit-logged.

**Priority**: P0

### FR-604: View Tasks

**Description**: Managers can view all tasks they created; developers can view tasks assigned to them.

**Acceptance Criteria**:
- Managers see their tasks with status, recommendations, and assignments.
- Developers see tasks assigned to them with status and details.
- Both support pagination and filtering.
- Admins see all tasks.

**Priority**: P0

---

## FR-700: AI Recommendation Engine

### FR-701: Generate Recommendations

**Description**: The AI recommendation engine generates a ranked list of best-fit developers for a task.

**Acceptance Criteria**:
- Triggered automatically on task creation or manual refresh.
- Generates a composite score per candidate based on:
  - Skill match (40% weight)
  - Interest alignment (15% weight)
  - Experience relevance (20% weight)
  - Bandwidth availability (10% weight)
  - Career goal alignment (10% weight)
  - Historical performance (5% weight)
- Weights are configurable at the org level.
- Returns top-N (default 10) candidates with:
  - Composite score (0-100)
  - Per-dimension breakdown
  - Natural language explanation
  - Confidence score (LOW/MEDIUM/HIGH)
- Generation is asynchronous; manager is notified on completion.
- Results are cached until task requirements change.

**Priority**: P0

### FR-702: View Recommendations

**Description**: A manager can view AI-generated recommendations for a task.

**Acceptance Criteria**:
- Ranked list with developer name, title, composite score, and confidence.
- Expandable detail per recommendation showing dimension breakdown and explanation.
- Manager can shortlist candidates.
- Manager can provide feedback (accept/reject/override) per recommendation.
- Feedback is stored for model improvement.

**Priority**: P0

### FR-703: Regenerate Recommendations

**Description**: A manager can manually trigger recommendation regeneration.

**Acceptance Criteria**:
- Clears cached results.
- Regenerates with latest profile data.
- Previous feedback is preserved.
- Rate-limited to 1 regeneration per minute per task.

**Priority**: P0

### FR-704: Recommendation Explanation

**Description**: Each recommendation includes a natural-language explanation of why the developer is a good match.

**Acceptance Criteria**:
- Explanation references specific skills, projects, interests, and availability.
- Generated by LLM with structured input.
- Max 200 words.
- Includes a "potential concerns" section (e.g., "low bandwidth", "skill gap in X").

**Priority**: P0

### FR-705: Recommendation Feedback Loop

**Description**: Manager feedback on recommendations is captured and used for model improvement.

**Acceptance Criteria**:
- Feedback types: ACCEPTED, REJECTED, OVERRIDDEN (manager chose different developer).
- Feedback includes optional reason text.
- Feedback is stored with recommendation snapshot.
- Aggregated feedback metrics available in analytics.

**Priority**: P1

---

## FR-800: Assignment Workflow

### FR-801: Create Assignment Request

**Description**: A manager can send an assignment request to a developer for a task.

**Acceptance Criteria**:
- Manager selects a developer from recommendations or directly.
- Allocation percentage is specified (default 100%).
- Optional message to the developer.
- Assignment status: `PENDING`.
- Developer receives notification (in-app + email).
- Audit-logged.

**Priority**: P0

### FR-802: Developer Accepts Assignment

**Description**: A developer can accept an assignment request.

**Acceptance Criteria**:
- Developer can accept with optional comments.
- Status changes to `ACCEPTED`.
- Developer's bandwidth is reduced by allocation percentage.
- Task status changes to `ASSIGNED`.
- Manager receives notification.
- Other pending assignment requests for the same task may be voided (configurable).

**Priority**: P0

### FR-803: Developer Declines Assignment

**Description**: A developer can decline an assignment request.

**Acceptance Criteria**:
- Developer must provide a decline reason.
- Status changes to `DECLINED`.
- Manager receives notification with reason.
- Manager can select another candidate.
- Audit-logged.

**Priority**: P0

### FR-804: Complete Assignment

**Description**: A manager or developer can mark an assignment as completed.

**Acceptance Criteria**:
- Completion requires optional outcome summary.
- Status changes to `COMPLETED`.
- Developer's bandwidth is restored.
- Assignment feeds into historical performance score.
- Manager provides optional performance rating (1-5).

**Priority**: P0

### FR-805: Cancel Assignment

**Description**: A manager can cancel an active assignment.

**Acceptance Criteria**:
- Cancellation requires a reason.
- Status changes to `CANCELLED`.
- Developer's bandwidth is restored.
- Developer receives notification.
- Audit-logged.

**Priority**: P0

---

## FR-900: Notifications

### FR-901: In-App Notifications

**Description**: Users receive in-app notifications for key events.

**Acceptance Criteria**:
- Notification types: assignment request, assignment status change, recommendation generated, profile update suggestion, task status change.
- Notifications are stored and retrievable.
- Unread count is displayed.
- Notifications can be marked as read individually or in bulk.
- Older than 30 days are auto-archived.

**Priority**: P1

### FR-902: Email Notifications

**Description**: Users receive email notifications for key events (configurable per user).

**Acceptance Criteria**:
- Email types: assignment request, assignment status change, password reset, email verification.
- Users can opt in/out of email notifications per type in settings.
- Emails are templated and branded.
- Sent asynchronously via email service.
- Rate-limited to prevent flooding.

**Priority**: P1

### FR-903: Notification Preferences

**Description**: Users can configure their notification preferences.

**Acceptance Criteria**:
- Per-type toggle for in-app and email channels.
- Do-not-disturb windows configurable.
- Settings persist per user.

**Priority**: P1

---

## FR-1000: Analytics & Reporting

### FR-1001: Manager Team Analytics

**Description**: A manager can view analytics for their team.

**Acceptance Criteria**:
- Skill distribution chart (by category and proficiency).
- Workload distribution (bandwidth utilization per developer).
- Assignment history (completed, active, cancelled).
- Recommendation effectiveness (acceptance rate).
- Exportable as CSV.

**Priority**: P1

### FR-1002: Org-Level Analytics

**Description**: Admins can view organization-level analytics.

**Acceptance Criteria**:
- Total developer count and profile completion stats.
- Skill gap analysis (skills needed but low availability).
- Utilization trends over time.
- Recommendation effectiveness org-wide.
- Role distribution.

**Priority**: P1

### FR-1003: Developer Self-Analytics

**Description**: A developer can view their own analytics.

**Acceptance Criteria**:
- Profile completeness trend.
- Assignment history.
- Skills growth over time.
- Recommendation match rate (how often recommended vs. selected).

**Priority**: P2

---

## FR-1100: External Integrations

### FR-1101: GitHub Integration

**Description**: The system can sync developer GitHub activity to enrich profiles.

**Acceptance Criteria**:
- Developer connects GitHub account via OAuth.
- System retrieves top repositories, languages, and contribution stats.
- Skills are suggested based on GitHub activity (developer approves).
- Data is refreshed on a schedule (weekly) or on-demand.
- Developer can disconnect at any time.

**Priority**: P2

### FR-1102: Jira Integration

**Description**: The system can sync tasks with Jira.

**Acceptance Criteria**:
- Manager connects Jira project.
- Tasks can be imported from Jira.
- Assignment status syncs bidirectionally.
- Jira issue link is stored on the task.

**Priority**: P2

### FR-1103: Slack Integration

**Description**: The system can send notifications to Slack channels.

**Acceptance Criteria**:
- Admin configures Slack workspace connection.
- Notifications are sent to configured channels.
- Supported: assignment requests, status changes, recommendations ready.
- Configurable per notification type.

**Priority**: P2

---

*Each functional requirement maps to specific API endpoints (see `docs/api/`), database entities (see `docs/database/`), and test cases (see `docs/testing/`).*
