# ADR-0001 — Hexagonal architecture with manual wiring

Status: accepted · Date: 2026-12-13 (records a decision already in place)

## Context
The backend serves a chatbot whose entry points will multiply (HTTP today, messaging channels and LLM tools) and
whose infrastructure may change (LLM provider, database access). Business rules (reservation capacity, opening hours)
must be testable without a database or a model. The team wants code that AI agents can extend safely.

## Options considered
- **Layered application with a DI framework** (e.g. Spring): familiar, but business rules tend to leak into
  controllers and repositories, and the container hides the wiring.
- **Hexagonal architecture with a DI framework**: clear boundaries, but a framework the small code base does not need.
- **Hexagonal architecture with manual wiring**: boundaries enforced by packages and an architecture test; every
  object created by hand in one composition root.

## Decision
Hexagonal architecture with manual wiring: modules `app` → `config` (composition root) → `features:conversation` →
`shared`; inside the feature, `domain`, `application` (use cases, outbound ports, services) and `adapter`
(`inbound`, `outbound`). Every feature object is created in `ConversationModule`. LLM tools are inbound adapters.

## Consequences
- Business rules are plain Java, tested in milliseconds; adapters are replaceable.
- A new adapter, tool or controller must be wired by hand in `ConversationModule`.
- Boundaries are checked by `ArchitectureTest` (ARCH-009).
- No framework features such as scopes or lifecycle hooks: they are written explicitly when needed.
