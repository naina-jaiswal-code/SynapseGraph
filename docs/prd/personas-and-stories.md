# User Personas and User Stories

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. User Personas

### Persona 1: Sarah — Engineering Manager

| Attribute          | Value                                                        |
|--------------------|-------------------------------------------------------------|
| Name               | Sarah Chen                                                  |
| Role               | Engineering Manager                                         |
| Team Size          | 8-12 developers                                             |
| Experience         | 10 years engineering, 3 years managing                      |
| Org Size           | 80 engineers                                                |
| Technical Skill    | Medium (former senior developer, now mostly management)     |

**Background**: Sarah manages a platform engineering team. She is responsible for staffing new projects, ensuring her developers are growing, and reporting team health to her VP. She frequently receives new project requests and needs to quickly identify who has the right skills and availability.

**Pain Points**:
- Spends 2-3 hours per new project figuring out who to assign.
- Has an outdated skill matrix in a spreadsheet that nobody updates.
- Doesn't know if her developers are interested in the work she assigns them.
- Loses track of who is overloaded and who has capacity.
- New team members take weeks to understand team capabilities.

**Goals**:
- Find the best-fit developer for any task in under 5 minutes.
- Ensure assignments align with developer career goals.
- Get a real-time view of team workload and skill distribution.
- Justify staffing decisions with data.

**Needs from SynapseGraph**:
- Manager dashboard with team overview.
- AI recommendations with clear explanations.
- Workload and bandwidth visibility.
- Analytics for team health reporting.

---

### Persona 2: Marcus — Senior Developer

| Attribute          | Value                                                        |
|--------------------|-------------------------------------------------------------|
| Name               | Marcus Johnson                                              |
| Role               | Senior Software Engineer                                    |
| Experience         | 6 years                                                     |
| Org Size           | 150 engineers                                               |
| Technical Skill    | High                                                        |

**Background**: Marcus is a strong backend engineer who wants to grow into distributed systems and eventually a tech lead role. He feels like his manager doesn't know about his interest in these areas and keeps assigning him CRUD work. He wants visibility into interesting projects across the org.

**Pain Points**:
- Gets assigned to work that doesn't align with his career goals.
- Has no visibility into upcoming projects that match his interests.
- Feels like his skills are underutilized.
- Doesn't want to seem difficult by rejecting assignments.

**Goals**:
- Maintain a profile that reflects his real skills and interests.
- Be proactively matched to growth opportunities.
- Have a say in what he works on without being confrontational.
- Track his professional growth over time.

**Needs from SynapseGraph**:
- Developer profile with skills, interests, and career goals.
- Opportunity recommendations aligned with aspirations.
- Assignment accept/decline workflow with reasons.
- Self-analytics showing growth trajectory.

---

### Persona 3: Priya — Platform Administrator

| Attribute          | Value                                                        |
|--------------------|-------------------------------------------------------------|
| Name               | Priya Patel                                                 |
| Role               | Platform Admin / IT Operations                              |
| Experience         | 8 years                                                     |
| Org Size           | 300 engineers                                               |
| Technical Skill    | High                                                        |

**Background**: Priya manages internal tools and is responsible for deploying and configuring SynapseGraph. She needs to manage user accounts, roles, and organization settings, and ensure the platform is secure and compliant.

**Pain Points**:
- Needs granular control over who can access what.
- Needs audit trails for compliance.
- Needs to configure AI recommendation weights per org needs.
- Needs to integrate with existing systems (Jira, Slack, GitHub).

**Goals**:
- Securely manage the platform with minimal operational overhead.
- Have full visibility into platform usage and health.
- Configure the platform to fit org-specific needs.

**Needs from SynapseGraph**:
- Admin console for user and role management.
- Audit log access and export.
- Organization settings (recommendation weights, notification config).
- Integration configuration.
- Platform health monitoring.

---

### Persona 4: David — VP of Engineering (Secondary)

| Attribute          | Value                                                        |
|--------------------|-------------------------------------------------------------|
| Name               | David Kim                                                   |
| Role               | VP of Engineering                                           |
| Team Size          | Oversees 5 managers, 80 engineers                            |
| Experience         | 15 years                                                   |

**Background**: David needs org-level visibility into talent distribution, skill gaps, and utilization. He uses this data for hiring decisions, reorg planning, and executive reporting.

**Goals**:
- Understand org-wide skill distribution and gaps.
- Track utilization trends.
- Make data-driven hiring and reorg decisions.

**Needs from SynapseGraph**:
- Org-level analytics dashboard.
- Skill gap analysis.
- Utilization trends.
- Exportable reports.

---

## 2. User Stories

### Epic: Authentication & Onboarding

#### US-001: Developer Registration
> **As a** developer,
> **I want to** register for an account using my email and password,
> **So that** I can create my professional profile and receive opportunity recommendations.

**Acceptance Criteria**:
- Email is unique and validated for format.
- Password meets complexity requirements.
- Verification email is sent.
- Account is created in `PENDING_VERIFICATION` status.

**Priority**: P0 | **Estimate**: 3

#### US-002: Email Verification
> **As a** newly registered user,
> **I want to** verify my email address,
> **So that** I can log in and start using the platform.

**Acceptance Criteria**:
- Clicking the verification link activates the account.
- Link expires after 24 hours.
- Expired links can request a new verification email.

**Priority**: P0 | **Estimate**: 2

#### US-003: Login
> **As a** registered and verified user,
> **I want to** log in with my credentials,
> **So that** I can access the platform.

**Acceptance Criteria**:
- Valid credentials return JWT tokens.
- Invalid credentials return appropriate error.
- Locked accounts show lockout message.

**Priority**: P0 | **Estimate**: 3

#### US-004: Password Reset
> **As a** user who forgot my password,
> **I want to** reset it via email,
> **So that** I can regain access to my account.

**Acceptance Criteria**:
- Reset email sent to registered address.
- Link is single-use with 30-minute expiry.
- New password meets complexity requirements.
- All existing tokens revoked.

**Priority**: P0 | **Estimate**: 3

#### US-005: Role Assignment
> **As an** admin,
> **I want to** assign roles to users,
> **So that** they have appropriate access to platform features.

**Acceptance Criteria**:
- Admin can assign DEVELOPER, MANAGER, or ADMIN roles.
- User can have multiple roles.
- Role change is audit-logged.
- User receives notification of role change.

**Priority**: P0 | **Estimate**: 2

---

### Epic: Developer Profile

#### US-010: Create Profile
> **As a** developer,
> **I want to** create my professional profile,
> **So that** the AI can match me to relevant opportunities.

**Acceptance Criteria**:
- Required fields: full name, title, bio.
- Optional fields: location, timezone, avatar, social links.
- Profile completeness score displayed.
- Profile auto-created on first login with defaults.

**Priority**: P0 | **Estimate**: 3

#### US-011: Update Profile
> **As a** developer,
> **I want to** update my profile information,
> **So that** my profile stays current and accurate.

**Acceptance Criteria**:
- All fields editable.
- Changes saved with optimistic locking.
- Completeness score recalculated.
- Changes audit-logged.

**Priority**: P0 | **Estimate**: 2

#### US-012: View Profile Completeness
> **As a** developer,
> **I want to** see my profile completeness score,
> **So that** I know what to fill in to improve my match rate.

**Acceptance Criteria**:
- Score displayed as percentage.
- Missing fields highlighted with suggestions.
- Score updates in real-time on changes.

**Priority**: P1 | **Estimate**: 2

---

### Epic: Skills & Interests

#### US-020: Add Skill
> **As a** developer,
> **I want to** add a skill with my proficiency level,
> **So that** the AI knows what I can do.

**Acceptance Criteria**:
- Skill selected from taxonomy or custom-added.
- Proficiency level: BEGINNER, INTERMEDIATE, ADVANCED, EXPERT.
- Optional: years of experience, last used date.
- Duplicate prevention.

**Priority**: P0 | **Estimate**: 3

#### US-021: Add Interest
> **As a** developer,
> **I want to** add my professional interests,
> **So that** the AI can recommend work I'd enjoy.

**Acceptance Criteria**:
- Interest selected from taxonomy or custom-added.
- Max 20 interests.
- Can remove interests.

**Priority**: P0 | **Estimate**: 2

#### US-022: Set Career Goals
> **As a** developer,
> **I want to** set my career goals,
> **So that** the AI recommends opportunities that align with my growth.

**Acceptance Criteria**:
- Target role, desired skills, growth areas.
- Free-text with optional structured tags.
- Factors into career goal alignment score.

**Priority**: P1 | **Estimate**: 2

---

### Epic: Projects & Experience

#### US-030: Add Project
> **As a** developer,
> **I want to** add a project I worked on,
> **So that** my experience is reflected in recommendations.

**Acceptance Criteria**:
- Project name, description, role, dates, technologies, outcomes.
- Technologies link to skill taxonomy.
- Multiple projects supported.

**Priority**: P0 | **Estimate**: 3

#### US-031: Update Project
> **As a** developer,
> **I want to** update a project's details,
> **So that** my experience record is accurate.

**Acceptance Criteria**:
- All fields editable.
- Changes audit-logged.

**Priority**: P0 | **Estimate**: 2

---

### Epic: Bandwidth & Availability

#### US-040: Set Bandwidth
> **As a** developer,
> **I want to** set my current bandwidth,
> **So that** the AI doesn't recommend me when I'm fully allocated.

**Acceptance Criteria**:
- Bandwidth percentage 0-100%.
- Manual or auto-calculated mode.
- Low availability flag at < 20%.

**Priority**: P0 | **Estimate**: 2

#### US-041: Set Unavailability
> **As a** developer,
> **I want to** mark periods when I'm unavailable,
> **So that** I'm not recommended for tasks during those times.

**Acceptance Criteria**:
- Date range specification.
- Reason optional.
- AI excludes developer for tasks overlapping unavailable period.

**Priority**: P0 | **Estimate**: 2

---

### Epic: Manager Dashboard

#### US-050: View Team Overview
> **As a** manager,
> **I want to** see an overview of my team,
> **So that** I understand current workload and capabilities.

**Acceptance Criteria**:
- Team member list with name, title, bandwidth, key skills.
- Workload distribution chart.
- Filter by skill, availability, role.
- Paginated.

**Priority**: P0 | **Estimate**: 5

#### US-051: Search Team
> **As a** manager,
> **I want to** search my team by skill or name,
> **So that** I can quickly find developers with specific capabilities.

**Acceptance Criteria**:
- Search by name, title, skill, or interest.
- Results show match highlights.
- Paginated with debounced search.

**Priority**: P0 | **Estimate**: 3

---

### Epic: Task & Assignment

#### US-060: Create Task
> **As a** manager,
> **I want to** create a task with required skills,
> **So that** the AI can recommend the best developers.

**Acceptance Criteria**:
- Title, description, required skills, complexity, timeline.
- Task created in `OPEN` status.
- AI recommendations triggered automatically.

**Priority**: P0 | **Estimate**: 3

#### US-061: View Recommendations
> **As a** manager,
> **I want to** view AI recommendations for a task,
> **So that** I can choose the best developer.

**Acceptance Criteria**:
- Ranked list with scores and explanations.
- Per-dimension breakdown expandable.
- Shortlist and feedback options.

**Priority**: P0 | **Estimate**: 5

#### US-062: Send Assignment Request
> **As a** manager,
> **I want to** send an assignment request to a developer,
> **So that** they can accept or decline the work.

**Acceptance Criteria**:
- Select developer, set allocation %, optional message.
- Developer notified (in-app + email).
- Status tracked.

**Priority**: P0 | **Estimate**: 3

#### US-063: Accept Assignment
> **As a** developer,
> **I want to** accept an assignment,
> **So that** I can start working on it.

**Acceptance Criteria**:
- Accept with optional comments.
- Bandwidth reduced by allocation %.
- Manager notified.

**Priority**: P0 | **Estimate**: 2

#### US-064: Decline Assignment
> **As a** developer,
> **I want to** decline an assignment with a reason,
> **So that** my manager understands why and can find someone else.

**Acceptance Criteria**:
- Reason required.
- Manager notified with reason.
- Manager can select another candidate.

**Priority**: P0 | **Estimate**: 2

#### US-065: Complete Assignment
> **As a** manager,
> **I want to** mark an assignment as complete,
> **So that** the developer's bandwidth is freed and performance is recorded.

**Acceptance Criteria**:
- Optional outcome summary.
- Optional performance rating (1-5).
- Bandwidth restored.
- Feeds into historical performance.

**Priority**: P0 | **Estimate**: 2

---

### Epic: AI Recommendations

#### US-070: Get Recommendations
> **As a** manager,
> **I want to** get AI recommendations for a task,
> **So that** I can make an informed staffing decision.

**Acceptance Criteria**:
- Top-N ranked developers with composite scores.
- Per-dimension breakdown.
- Natural-language explanation.
- Confidence indicator.

**Priority**: P0 | **Estimate**: 8

#### US-071: Understand Recommendation
> **As a** manager,
> **I want to** understand why a developer was recommended,
> **So that** I can trust and validate the AI's suggestion.

**Acceptance Criteria**:
- Explanation references specific skills, projects, interests.
- Potential concerns highlighted.
- Max 200 words.

**Priority**: P0 | **Estimate**: 3

#### US-072: Provide Recommendation Feedback
> **As a** manager,
> **I want to** provide feedback on recommendations,
> **So that** the AI improves over time.

**Acceptance Criteria**:
- Accept, reject, or override options.
- Optional reason text.
- Feedback stored with recommendation snapshot.

**Priority**: P1 | **Estimate**: 3

---

### Epic: Notifications

#### US-080: Receive In-App Notifications
> **As a** user,
> **I want to** receive in-app notifications,
> **So that** I'm aware of important events without checking constantly.

**Acceptance Criteria**:
- Notification types: assignment, recommendation, status change.
- Unread count badge.
- Mark as read individually or bulk.
- Auto-archive after 30 days.

**Priority**: P1 | **Estimate**: 3

#### US-081: Receive Email Notifications
> **As a** user,
> **I want to** receive email notifications for important events,
> **So that** I'm informed even when not on the platform.

**Acceptance Criteria**:
- Configurable per type.
- Templated and branded.
- Sent asynchronously.

**Priority**: P1 | **Estimate**: 3

#### US-082: Configure Notification Preferences
> **As a** user,
> **I want to** configure which notifications I receive and how,
> **So that** I control my notification experience.

**Acceptance Criteria**:
- Per-type toggle for in-app and email.
- Do-not-disturb windows.
- Settings persist.

**Priority**: P1 | **Estimate**: 2

---

### Epic: Analytics

#### US-090: View Team Analytics
> **As a** manager,
> **I want to** view team analytics,
> **So that** I can report on team health and make data-driven decisions.

**Acceptance Criteria**:
- Skill distribution, workload, assignment history.
- Recommendation effectiveness.
- CSV export.

**Priority**: P1 | **Estimate**: 5

#### US-091: View Org Analytics
> **As an** admin,
> **I want to** view organization-level analytics,
> **So that** I can understand talent distribution and gaps.

**Acceptance Criteria**:
- Total developers, profile completion, skill gaps.
- Utilization trends.
- Role distribution.

**Priority**: P1 | **Estimate**: 5

---

### Epic: External Integrations

#### US-100: Connect GitHub
> **As a** developer,
> **I want to** connect my GitHub account,
> **So that** my skills are enriched from real contribution data.

**Acceptance Criteria**:
- OAuth connection.
- Top repos, languages, contribution stats.
- Skill suggestions require approval.

**Priority**: P2 | **Estimate**: 5

#### US-101: Connect Jira
> **As a** manager,
> **I want to** sync tasks with Jira,
> **So that** assignment status stays in sync.

**Acceptance Criteria**:
- Jira project connection.
- Task import.
- Bidirectional status sync.

**Priority**: P2 | **Estimate**: 5

#### US-102: Connect Slack
> **As an** admin,
> **I want to** send notifications to Slack,
> **So that** the team is informed on their existing channels.

**Acceptance Criteria**:
- Slack workspace connection.
- Configurable notification types and channels.

**Priority**: P2 | **Estimate**: 3

---

## 3. Story Mapping

```mermaid
flowchart LR
    subgraph Onboarding[Onboarding → Profile Setup → Profile Maintenance]
        O1[Registration] --> O2[Create Profile] --> O3[Add Skills]
        O4[Email Verify] --> O5[Set Bandwidth] --> O6[Add Interests]
        O7[Login] --> O8[Set Career Goals] --> O9[Add Projects]
        O10[Password Reset] --> O11[Update Profile]
        O12[Role Assign] --> O13[Complete Profile]
    end

    subgraph TaskFlow[Task Creation → AI Recommendations → Assignment → Completion]
        T1[Create Task] --> R1[Get Recommendations] --> A1[Send Request] --> C1[Mark Complete]
        T2[Update Task] --> R2[View Explanations] --> A2[Developer Accept] --> C2[Rate Performance]
        T3[Cancel Task] --> R3[Provide Feedback] --> A3[Developer Decline] --> C3[Cancel Assignment]
        R4[Regenerate] --> A4[Reassign]
    end

    subgraph DashFlow[Dashboard → Search → Analytics → Notifications → Settings]
        D1[Team View] --> S1[Search by Skill/Org] --> AN1[Team Stats] --> N1[In-App Notifs] --> SE1[Preferences]
        D2[Workload] --> S2[Name/Title] --> AN2[Org Stats] --> N2[Email Notifs] --> SE2[Notification Config]
        D3[Filters] --> AN3[Skill Gaps] --> N3[DND Windows]
    end
```

---

## 4. Priority Matrix

| Priority | Count | Description                          |
|----------|--------|--------------------------------------|
| P0       | 22     | Must-have for MVP                    |
| P1       | 12     | Important, included in MVP           |
| P2       | 6      | Nice-to-have, post-MVP               |
| **Total**| **40** |                                      |

---

*User stories are traced to functional requirements (FR-xxx), API endpoints, and test cases via the task backlog.*
