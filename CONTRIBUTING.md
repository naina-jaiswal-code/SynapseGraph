# Contributing to SynapseGraph

Thank you for your interest in contributing to SynapseGraph! This document outlines the process for contributing to the project.

---

## Getting Started

1. Clone the repository
2. Copy `.env.example` to `.env` and fill in values
3. Start services: `docker compose up -d`
4. See [Docker & Local Dev Setup](docs/deployment/docker-local-dev-setup.md) for details

---

## Development Workflow

### Branch Strategy

- Branch from `develop`
- Naming: `feature/SG-{task-id}-{description}`, `fix/SG-{task-id}-{description}`
- One logical change per PR
- Squash merge to `develop`

### Commit Messages

Follow [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(auth): implement JWT token rotation (SG-104)
fix(profile): correct completeness calculation (SG-202)
docs(api): update recommendation schema
test(auth): add lockout integration tests (SG-112)
```

### Pull Requests

1. All CI checks must pass (lint, test, build, security scan)
2. At least one approval required
3. PR template must be filled out
4. Tests are mandatory for all new code
5. Documentation must be updated when APIs or architecture change

---

## Coding Standards

See [Coding Standards](docs/architecture/coding-standards.md) for detailed rules on:

- Java/Spring Boot backend conventions
- TypeScript/React frontend conventions
- AI service conventions
- Database migration standards
- API design standards
- Testing requirements
- Security checklist

### Key Rules

- **No PR without tests** — unit tests required, integration tests for API changes
- **No placeholder code** — production-ready from day one
- **No secrets in code** — use environment variables
- **No `any` types** in TypeScript — use `unknown` if truly unknown
- **No field injection** — constructor injection only in Spring
- **No raw SQL** — use JPA/Hibernate parameterized queries
- **Coverage**: Backend > 80%, Frontend > 70%

---

## Testing

```bash
# Backend unit + integration tests
cd apps/backend && mvn verify

# Frontend component tests
cd apps/frontend && pnpm test:coverage

# AI service tests
cd apps/ai-service && mvn verify

# Integration tests via Docker Compose
docker compose up -d --build
# Run smoke tests...
```

Every feature must include:
- Unit tests for service logic
- Integration tests for API endpoints (backend)
- Component tests for UI (frontend)
- Edge case and negative path tests

---

## Documentation Updates

When you complete a feature, update:

- API documentation (if endpoints changed)
- Database schema (if migrations added)
- Architecture docs (if structural changes)
- Task backlog (update task status)
- Change log (add entry)

---

## Reporting Issues

Use the GitHub issue tracker. Include:
- Description of the issue
- Steps to reproduce
- Expected vs actual behavior
- Environment details
- Screenshots (if UI issue)

---

## Code of Conduct

- Be respectful and constructive in reviews and discussions
- Review the code, not the person
- Help others learn and grow
- Prioritize production quality over speed

---

Thank you for contributing to SynapseGraph!
