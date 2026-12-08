# Stockastic

Stockastic is a specification-driven stock investment and portfolio management platform.

## Repository layout

- `frontend/` — React/Vite frontend foundation
- `services/` — independently deployable platform and domain services
- `contracts/` — versioned API and event contracts
- `database/` — service-owned migration and seed areas
- `infrastructure/` — local infrastructure and observability configuration
- `docs/` — requirements, architecture, development, and planning references
- `.specify/` — Spec Kit project templates, scripts, and workflows

## Development workflow

Production behavior is specification-driven. Read the constitution and relevant approved
specification before implementation. Use the approved shared team tracker for live execution
status and the repository tracker workbook as a versioned planning snapshot.

The standard workflow is:

```text
specify → clarify → plan → checklist → tasks → analyze → implement → converge
```

## Local setup

See [`frontend/README.md`](frontend/README.md) for the currently implemented frontend prerequisites,
run commands, validation steps, and Gateway expectations. Service and infrastructure setup must be
documented alongside those implementations as they are added.

The shared local PostgreSQL runtime is defined in [`compose.yaml`](compose.yaml). See
[`infrastructure/postgres/README.md`](infrastructure/postgres/README.md) for startup,
connectivity, persistence, and service-owner handoff instructions.

Internal service authentication is defined in
[`contracts/platform/internal-service-auth-v1.md`](contracts/platform/internal-service-auth-v1.md).
It is disabled by the local profiles and must be enabled with deployment-provided
issuer, JWK, caller, and client-secret configuration for inter-service traffic.
