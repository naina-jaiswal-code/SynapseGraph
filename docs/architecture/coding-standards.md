# Coding Standards and Contribution Guidelines

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. General Principles

- **Production-ready from day one.** No placeholder code, no `TODO` without a linked issue.
- **Readable over clever.** Code is read 10x more than it's written. Optimize for the reader.
- **Small, focused changes.** One logical change per PR. Easy to review, easy to revert.
- **Test before you ship.** No PR is merged without tests. No exceptions.
- **Document why, not what.** The code shows what; comments and docs explain why.
- **Fail fast, fail loud.** Validate early, throw meaningful exceptions, surface errors immediately.

---

## 2. Git Workflow

### 2.1 Branch Strategy

```
main (production-ready)
  └── develop (integration)
       ├── feature/SG-100-implement-auth-service
       ├── fix/SG-200-token-refresh-bug
       └── docs/update-api-documentation
```

| Branch Type | Pattern | From | Merge To |
|-------------|---------|------|----------|
| Feature | `feature/SG-{id}-{description}` | develop | develop |
| Bug fix | `fix/SG-{id}-{description}` | develop | develop |
| Hotfix | `hotfix/SG-{id}-{description}` | main | main + develop |
| Docs | `docs/{description}` | develop | develop |
| Release | `release/v{version}` | develop | main |

### 2.2 Commit Messages (Conventional Commits)

```
<type>(<scope>): <description>

[optional body]

[optional footer]
```

| Type | Usage |
|------|-------|
| `feat` | New feature |
| `fix` | Bug fix |
| `docs` | Documentation only |
| `test` | Test additions/changes |
| `refactor` | Code change that neither fixes a bug nor adds a feature |
| `perf` | Performance improvement |
| `chore` | Build, CI, tooling, dependencies |
| `ci` | CI configuration changes |

Examples:
```
feat(auth): implement JWT token rotation with reuse detection (SG-104)
fix(profile): correct profile completeness calculation for empty skills (SG-202)
docs(api): update recommendation endpoint response schema
test(auth): add integration tests for account lockout (SG-112)
```

### 2.3 Pull Request Process

1. Create a branch from `develop` following the naming convention.
2. Make small, focused commits.
3. Push and create a PR against `develop`.
4. PR template must be filled out (see below).
5. All CI checks must pass.
6. At least one approval required.
7. Squash merge to keep history clean.
8. Delete the branch after merge.

### 2.4 PR Template

```markdown
## Description
[What does this PR do and why?]

## Related Task
[SG-XXX]

## Type of Change
- [ ] feat: New feature
- [ ] fix: Bug fix
- [ ] docs: Documentation
- [ ] test: Tests
- [ ] refactor: Refactoring
- [ ] breaking: Breaking change

## Checklist
- [ ] Code follows coding standards
- [ ] Self-reviewed my code
- [ ] Comments added for complex logic
- [ ] Unit tests written and passing
- [ ] Integration tests written and passing (if applicable)
- [ ] All CI checks pass
- [ ] Documentation updated (if applicable)
- [ ] No new warnings generated
- [ ] No secrets/credentials in code
```

---

## 3. Backend Coding Standards (Java / Spring Boot)

### 3.1 Naming Conventions

| Element | Convention | Example |
|---------|-----------|---------|
| Package | lowercase, domain-driven | `com.synapsegraph.identity.service` |
| Class | PascalCase | `AuthService`, `ProfileController` |
| Interface | PascalCase, no prefix | `LlmClient`, `ProfileRepository` |
| Method | camelCase, verb-first | `findById`, `generateRecommendations` |
| Variable | camelCase | `developerProfile`, `compositeScore` |
| Constant | UPPER_SNAKE_CASE | `MAX_PAGE_SIZE`, `JWT_EXPIRY_MINUTES` |
| Enum | PascalCase | `TaskStatus`, `ProficiencyLevel` |
| Generic type | single uppercase | `T`, `E` |

### 3.2 Class Structure

```java
/**
 * Service for managing developer profiles.
 * Handles CRUD operations, completeness calculation, and
 * triggers recommendation score recalculation on changes.
 */
@Service
@Transactional
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final ProfileCompletenessService completenessService;
    private final RecommendationTriggerService recommendationTrigger;

    // Constructor injection (no @Autowired, no field injection)
    public ProfileService(ProfileRepository profileRepository,
                          ProfileCompletenessService completenessService,
                          RecommendationTriggerService recommendationTrigger) {
        this.profileRepository = profileRepository;
        this.completenessService = completenessService;
        this.recommendationTrigger = recommendationTrigger;
    }

    // Public methods first, then private helpers
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        Profile profile = profileRepository.findByUserId(userId)
            .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
        return toResponse(profile);
    }

    public ProfileResponse updateProfile(UUID userId, ProfileRequest request) {
        Profile profile = profileRepository.findByUserId(userId)
            .orElseThrow(() -> new EntityNotFoundException("Profile", userId));

        applyUpdates(profile, request);
        profile = profileRepository.save(profile);

        double completeness = completenessService.calculate(profile);
        profile.setCompletenessPct(completeness);

        recommendationTrigger.triggerRecalculation(userId);

        return toResponse(profile);
    }

    // Private helpers at the bottom
    private void applyUpdates(Profile profile, ProfileRequest request) {
        // ...
    }

    private ProfileResponse toResponse(Profile profile) {
        // ...
    }
}
```

### 3.3 Rules

| Rule | Detail |
|------|--------|
| Dependency injection | Constructor injection only. No `@Autowired` field injection. |
| Transactions | `@Transactional` on service methods. `readOnly = true` for reads. |
| Null handling | Use `Optional` for repository returns. Never return null from service methods. |
| Exceptions | Throw domain exceptions (`EntityNotFoundException`, `BusinessException`). Never throw raw `RuntimeException`. |
| Validation | Use Jakarta Validation (`@Valid`, `@NotBlank`, `@Size`) on request DTOs. |
| DTOs | Never expose entities to controllers. Always map to response DTOs. |
| Logging | SLF4J with parameterized messages: `log.info("User {} logged in", userId)`. Never string concatenation. |
| Comments | Javadoc on public methods. `//` comments only for non-obvious logic. No commented-out code. |
| Constants | No magic numbers or strings. Use constants or enums. |
| Streams | Prefer streams for collections. Avoid deeply nested streams (> 2 levels). |
| Records | Use Java records for DTOs where possible. |

### 3.4 Controller Pattern

```java
@RestController
@RequestMapping("/api/v1/profiles")
@RequiredArgsConstructor
@Tag(name = "Profiles", description = "Developer profile management")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('DEVELOPER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Get current user's profile")
    public ResponseEntity<ApiResponse<ProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
            ApiResponse.success(profileService.getProfile(principal.getId()))
        );
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('DEVELOPER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Update current user's profile")
    public ResponseEntity<ApiResponse<ProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.ok(
            ApiResponse.success(profileService.updateProfile(principal.getId(), request))
        );
    }
}
```

### 3.5 Testing Standards

```java
@DisplayName("ProfileService")
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private ProfileCompletenessService completenessService;

    @InjectMocks
    private ProfileService profileService;

    @Nested
    @DisplayName("getProfile()")
    class GetProfile {

        @Test
        @DisplayName("should return profile when user exists")
        void shouldReturnProfileWhenUserExists() {
            // Given
            UUID userId = UUID.randomUUID();
            Profile profile = Profile.builder().userId(userId).build();
            when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));

            // When
            ProfileResponse response = profileService.getProfile(userId);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getUserId()).isEqualTo(userId);
            verify(profileRepository).findByUserId(userId);
        }

        @Test
        @DisplayName("should throw EntityNotFoundException when profile not found")
        void shouldThrowWhenProfileNotFound() {
            // Given
            UUID userId = UUID.randomUUID();
            when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> profileService.getProfile(userId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Profile");
        }
    }
}
```

| Test Rule | Detail |
|-----------|--------|
| Test naming | `should{ExpectedBehavior}When{Condition}` |
| Test structure | Given / When / Then (with comments) |
| Test framework | JUnit 5 + Mockito + AssertJ |
| Test data | Use builders or test fixtures. No hardcoded magic values. |
| Integration tests | Use Testcontainers for real PostgreSQL/Redis. |
| Coverage | > 80% line coverage, > 70% branch coverage. |
| Naming | `@DisplayName` on test classes, `@Nested` for grouping by method. |

---

## 4. Frontend Coding Standards (TypeScript / React / Next.js)

### 4.1 Naming Conventions

| Element | Convention | Example |
|---------|-----------|---------|
| Component | PascalCase | `RecommendationCard`, `ProfileEditForm` |
| Hook | camelCase, `use` prefix | `useAuth`, `useProfile` |
| Page | `page.tsx` (Next.js convention) | `src/app/dashboard/page.tsx` |
| Utility | camelCase | `formatDate`, `cn` |
| Type/Interface | PascalCase | `ProfileResponse`, `TaskStatus` |
| Constant | UPPER_SNAKE_CASE | `API_BASE_URL`, `MAX_FILE_SIZE` |
| CSS class | kebab-case (Tailwind) | `class="bg-white rounded-lg"` |

### 4.2 Component Structure

```tsx
import { useState } from 'react';
import { Card, CardHeader, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { SkillBadge } from './SkillBadge';
import type { DeveloperProfile } from '@/lib/types';

interface ProfileCardProps {
  profile: DeveloperProfile;
  onEdit?: () => void;
}

export function ProfileCard({ profile, onEdit }: ProfileCardProps) {
  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-semibold">{profile.fullName}</h3>
          {onEdit && (
            <Button variant="ghost" size="sm" onClick={onEdit}>
              Edit
            </Button>
          )}
        </div>
      </CardHeader>
      <CardContent>
        <p className="text-sm text-muted-foreground">{profile.title}</p>
        <div className="mt-4 flex flex-wrap gap-2">
          {profile.skills.map((skill) => (
            <SkillBadge key={skill.id} skill={skill} />
          ))}
        </div>
      </CardContent>
    </Card>
  );
}
```

### 4.3 Rules

| Rule | Detail |
|------|--------|
| Imports | Named imports. Group: external, internal, types. Sort with ESLint. |
| Components | Function components only. No class components. |
| Props | Always define an interface for props. Destructure in function signature. |
| State | Zustand for global state. `useState` for local component state. |
| Server state | SWR for all API calls. Never use `useEffect` for data fetching. |
| Styling | Tailwind utility classes. Extract to `cn()` helper for conditionals. |
| File structure | One component per file. Co-locate tests: `ProfileCard.test.tsx`. |
| Types | Never use `any`. Use `unknown` if type is truly unknown. |
| Error handling | Error boundaries per route. Error states in every data view. |
| Loading | Skeleton components for every data view. |
| Accessibility | Semantic HTML. ARIA attributes where needed. Keyboard navigable. |
| Path aliases | `@/` maps to `src/`. Never use relative paths beyond one level. |

### 4.4 Testing Standards

```tsx
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ProfileCard } from './ProfileCard';
import { mockProfile } from '@/lib/test-utils';

describe('ProfileCard', () => {
  it('should display developer name and title', () => {
    render(<ProfileCard profile={mockProfile} />);
    expect(screen.getByText(mockProfile.fullName)).toBeInTheDocument();
    expect(screen.getByText(mockProfile.title)).toBeInTheDocument();
  });

  it('should call onEdit when edit button is clicked', async () => {
    const user = userEvent.setup();
    const onEdit = vi.fn();
    render(<ProfileCard profile={mockProfile} onEdit={onEdit} />);

    await user.click(screen.getByRole('button', { name: /edit/i }));

    expect(onEdit).toHaveBeenCalledOnce();
  });

  it('should not render edit button when onEdit is not provided', () => {
    render(<ProfileCard profile={mockProfile} />);
    expect(screen.queryByRole('button', { name: /edit/i })).not.toBeInTheDocument();
  });
});
```

---

## 5. AI Service Coding Standards

Follow the same Java/Spring Boot standards as the backend. Additional rules:

| Rule | Detail |
|------|--------|
| LLM prompts | Store prompt templates in `src/main/resources/prompts/`. Never inline in Java. |
| LLM calls | Always wrap in circuit breaker (Resilience4j). Always have a fallback. |
| Scoring | All scoring logic must be deterministic and unit-tested with known inputs/outputs. |
| No PII | Do not send sensitive PII to external LLM APIs. Send only necessary fields. |
| Token monitoring | Log token usage for every LLM call. |

---

## 6. Database Standards

| Rule | Detail |
|------|--------|
| Migrations | Flyway only. Never run DDL manually. |
| Migration order | `V{sequential_number}__{snake_case_description}.sql` |
| Never modify | Applied migrations are immutable. Create new ones for changes. |
| Destructive changes | Requires ADR + migration with rollback plan. |
| Indexes | Every foreign key column must have an index. |
| Naming | snake_case for tables, columns, constraints. See database design doc. |
| Data types | UUID for IDs, TIMESTAMPTZ for timestamps, JSONB for flexible data. |
| Soft delete | Use `deleted` boolean column. Never hard-delete audit-relevant data. |
| Optimistic locking | `version` column on all mutable entities. |
| Seed data | Separate migration for seed data (`V{n}__seed_initial_data.sql`). |

---

## 7. API Standards

| Rule | Detail |
|------|--------|
| Versioning | URL versioning: `/api/v1/` |
| Response envelope | `{ success, data, timestamp }` for success. RFC 7807 for errors. |
| Pagination | `page`, `size` query params. Max size 100. Return pagination metadata. |
| Filtering | Query params for filters. Document in OpenAPI. |
| Sorting | `sort=field,direction` query param. |
| Status codes | Use correct HTTP status codes (see API design doc). |
| Idempotency | Support `Idempotency-Key` header on POST/PUT/DELETE. |
| Auth | JWT Bearer token. `@PreAuthorize` on every controller method. |
| Docs | Every endpoint documented via springdoc-openapi annotations. |
| Breaking changes | New version + migration guide + deprecation notice. |

---

## 8. Code Review Guidelines

### 8.1 Reviewer Checklist

- [ ] Does the code follow coding standards?
- [ ] Are there tests? Do they cover edge cases and negative paths?
- [ ] Is there appropriate error handling?
- [ ] Are there any security concerns (injection, auth bypass, PII exposure)?
- [ ] Is the code readable and maintainable?
- [ ] Are there magic numbers/strings that should be constants?
- [ ] Is the API documentation updated if endpoints changed?
- [ ] Are database migrations correct and non-destructive?
- [ ] Is logging appropriate (not too verbose, not too sparse, no PII)?
- [ ] Is there any commented-out code or dead code?

### 8.2 Review Etiquette

- Review the code, not the person.
- Be specific: reference line numbers.
- Distinguish between blocking issues and suggestions.
- Approve when the code is good enough, not when it's perfect.
- Respond to comments within 24 hours.

---

## 9. Security Checklist

| Check | Detail |
|-------|--------|
| No secrets in code | API keys, passwords, tokens in env vars only |
| Input validation | All inputs validated (server-side) |
| SQL injection | Parameterized queries only (JPA/Hibernate) |
| XSS | React output escaping, no `dangerouslySetInnerHTML` |
| CSRF | CSRF protection on cookie-based endpoints |
| Auth checks | Every endpoint has `@PreAuthorize` |
| Rate limiting | Auth endpoints rate-limited |
| PII in logs | Masked/never logged |
| Dependency scan | Trivy in CI, no CRITICAL/HIGH vulnerabilities |
| JWT validation | Signature, expiry, issuer verified |

---

*These standards are enforced via CI pipeline, code review, and automated linting. Violations block merging.*
