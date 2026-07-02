# ADR-002: Modular Monolith Instead of Microservices for MVP

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-07-02 |
| Decider | Chief Architect |

## Context

SynapseGraph backend could be deployed as a monolith or as microservices. The platform has clear bounded contexts: Identity, Profile, Matching, Notification, Analytics, Integration.

## Decision

Use a **modular monolith** with clear bounded context boundaries for the MVP.

## Rationale

- Faster development: no inter-service communication overhead
- Simpler deployment: single container
- Easier debugging: single process, single database
- Bounded context boundaries are preserved as Java packages
- Each context has its own controllers, services, repositories, and domain
- Extraction to microservices is straightforward if boundaries are respected

## Consequences

- All contexts share a single PostgreSQL database
- No network latency between contexts
- Deployment is simpler but less independently scalable
- If a context needs independent scaling (e.g., AI service), it's already a separate service

## Future Migration

If a context needs to be extracted: move its package to a new Spring Boot module, replace in-process calls with HTTP/gRPC, split the database schema.
