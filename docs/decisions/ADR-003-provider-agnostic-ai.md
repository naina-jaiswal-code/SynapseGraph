# ADR-003: Provider-Agnostic AI Client with Ollama for Local Dev

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-07-02 |
| Decider | Chief Architect |

## Context

The AI recommendation engine needs LLM capabilities for explanation generation. Options:
1. OpenAI API only
2. Anthropic API only
3. Provider-agnostic with pluggable architecture

## Decision

Use a **provider-agnostic `LlmClient` interface** with pluggable implementations. Use **Ollama** with open-source models for local development.

## Rationale

- Avoids vendor lock-in
- Ollama enables local development without API costs or network dependency
- Privacy-conscious organizations can use self-hosted models
- Production can use OpenAI, Anthropic, or vLLM based on org preference
- Provider is selected via configuration, no code changes needed

## Consequences

- Each provider implementation must handle its own API format
- Error handling and fallback must be consistent across implementations
- `MockLlmClient` needed for testing without LLM availability
- Slightly more initial development effort for the abstraction

## Implementations

| Client | Provider | Use Case |
|--------|----------|----------|
| `OllamaLlmClient` | Ollama | Local dev, privacy-sensitive |
| `OpenAiLlmClient` | OpenAI | Production |
| `AnthropicLlmClient` | Anthropic | Production |
| `MockLlmClient` | Test stub | Testing |
