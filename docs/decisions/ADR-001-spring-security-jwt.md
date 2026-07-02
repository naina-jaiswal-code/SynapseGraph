# ADR-001: Use Spring Security + JWT Instead of External IdP for MVP

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-07-02 |
| Decider | Chief Architect |

## Context

SynapseGraph needs authentication and authorization. Options considered:
1. Spring Security + JWT (self-managed)
2. Keycloak (self-hosted OIDC provider)
3. Auth0 (managed SaaS)

## Decision

Use **Spring Security + JWT** for the MVP.

## Rationale

- Faster development: no external IdP to configure or operate
- Simpler local setup: fewer Docker containers
- Complete control over auth logic (lockout, audit, token rotation)
- Well-defined `AuthService` interface enables future migration to Keycloak/OIDC

## Consequences

- We are responsible for password hashing, token management, and security hardening
- No built-in SSO/SAML/OIDC until migration
- Future migration to Keycloak/OIDC requires adapter implementation but not full rewrite

## Future Migration

The `AuthService` interface isolates authentication logic. Swapping to Keycloak requires implementing a new `AuthService` (OIDC-backed) without changing service or controller layers.
