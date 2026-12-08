<!-- SPECKIT START -->
For additional context about technologies to be used, project structure,
shell commands, and other important information, read the current plan
at specs/006-md-us-004-display-current-quote/plan.md
<!-- SPECKIT END -->

# Stockastic Agent Instructions

These instructions apply to all development and documentation work in this repository.

## Spec Kit Naming

- Feature directories must use `<NNN>-<story-id>-<short-kebab-name>` when the feature belongs to a specific user story.
- Use lowercase story IDs in directory names, such as `md-us-004`.
- Keep official uppercase story IDs inside `spec.md`, `plan.md`, `tasks.md`, and user-story documents.
- Cross-cutting features without one story ID may use `<NNN>-<short-kebab-name>`.
- Do not rename an existing feature directory without updating all references and `.specify/feature.json`.
- New feature directories must not use vague names such as `current-quote`, `auth`, or `session` when a story ID is available.

## 1. Required Context

Before working on a feature:

1. Read the assigned user story under `docs/userstories/<domain>/<STORY-ID>.md`.
2. Read `docs/backend/backend-guidance.md` for backend work.
3. Read `docs/frontend/frontend-guidance.md` for frontend work.
4. Read the relevant service and platform contracts.
5. If a matching Spec Kit feature directory exists, read its `spec.md`, `plan.md`, and `tasks.md` when implementation has started.

Do not use an unrelated feature plan as requirements for the current feature.

## 2. Global Architecture Rules

- Java backend work uses Java 21 LTS.
- The API Gateway is the only public HTTP and WebSocket entry point.
- Frontend code must call the API Gateway only.
- Each service owns its business rules, database schema, migrations, and durable records.
- Services must not read or write another service's database schema.
- Cross-service communication must use approved versioned contracts.
- Redis is rebuildable cache/coordination state, not durable business truth.
- Keep changes limited to the assigned story and owning service.
- Do not introduce new services, databases, brokers, or libraries without an approved decision.

## 3. Backend Structure

Use the existing backend structure:

```text
controller/
dto/
  request/
  response/
entity/
exception/
mapper/
repository/
service/
  impl/
config/
```

Follow this request flow:

```text
Controller -> Service -> Repository or approved external adapter
```

- Controllers remain thin and do not call repositories directly.
- Business rules and transactions belong in services.
- Repositories remain persistence-focused.
- JPA entities are not exposed through API responses.
- Use constructor injection, existing error conventions, `@Valid`, and `@Validated` where applicable.
- Keep external-provider calls behind named adapter interfaces.

## 4. Naming and Class Documentation

- Use descriptive names for classes, methods, variables, DTOs, exceptions, configuration properties, and tests.
- Avoid vague names such as `Helper`, `Utils`, `Manager`, `Data`, `Common`, or `Handler` unless the existing architecture specifically requires them.
- Every newly created Java class must include author and version documentation.
- Comments must explain business intent, safety decisions, provider behavior, boundary rules, or non-obvious logic.
- Do not add comments that merely restate the code.

Example:

```java
/**
 * Resolves the latest normalized quote using the Redis snapshot
 * before requesting a bounded provider refresh.
 *
 * @author Stockastic Team
 * @version 1.0
 */
```

## 5. Constants and Text Literals

- Put reusable constants in the narrowest relevant constants file.
- Centralize route fragments, cache keys, error codes, provider fields, event names, freshness values, configuration keys, and repeated user-visible text.
- Do not scatter repeated literals throughout the code.
- Do not create one oversized global constants class.
- Store explicit SQL strings in the relevant `repository/SqlConstants.java`.
- Do not centralize JPA table and column names unnecessarily when annotations already express them.

## 6. Frontend Structure

Keep frontend code under the owning feature:

```text
frontend/src/features/<domain>/
├── components/
├── hooks/
├── screens/
├── api.js
├── state.js
└── routes.jsx
```

- Use the existing shared Gateway client and approved `/api/v1/**` paths only.
- Reuse shared components from `frontend/src/components/` before creating new ones.
- Keep one-screen request state local to the feature.
- Use Redux only for approved cross-route or application-level state.
- Do not persist credentials, tokens, private data, request metadata, or domain data unless explicitly approved.
- Screens must support applicable loading, success, empty, unavailable, denied, failure, stale, and delayed states.
- Support keyboard navigation, visible focus, accessible labels, announcements, responsive layouts, 320 CSS pixel width, and 200% zoom.
- Never implement backend authorization or financial business rules in the frontend.

## 7. Security and Data Handling

- Never log passwords, tokens, credentials, provider secrets, private URLs, stack traces, or raw sensitive payloads.
- Preserve correlation IDs across Gateway and service boundaries.
- Use safe, stable, machine-readable error codes.
- Never trust client-provided user IDs, roles, account IDs, or ownership claims.
- Public read routes must remain Gateway-only.
- Browser display WebSockets must never trigger financial mutations.
- Missing market data must remain unavailable, not zero.
- Preserve provider timestamps; never fabricate timestamps using the request time.

## 8. Database and Migration Rules

- Inspect the existing schema before adding a migration.
- Create a migration only when the approved story requires a schema change.
- Never modify an applied migration.
- Migrations must affect only the owning service schema.
- Add constraints and indexes required by the approved contract.
- Test clean installation and upgrade paths when migrations are added.
- Do not add durable tables for data explicitly defined as cache or coordination state.

## 9. Provider and Dependency Rules

For external providers:

- Use a replaceable adapter interface.
- Apply bounded timeouts.
- Limit request rate and concurrency.
- Retry only transient failures.
- Use exponential backoff with jitter.
- Respect `Retry-After` when available.
- Prevent cache stampedes.
- Coalesce concurrent requests for the same resource where applicable.
- Use circuit-breaker or fail-fast behavior after repeated failures.
- Validate provider responses before caching or returning them.
- Expose safe metrics for provider latency, failures, retries, rate limits, and unavailable data.

## 10. Testing Requirements

Every story must identify applicable tests:

- Unit tests for validation, calculations, and business rules.
- Integration tests for services, repositories, transactions, and dependencies.
- Contract tests for Gateway and approved service interfaces.
- Security tests for authentication, authorization, and boundary access.
- Concurrency and idempotency tests where duplicate requests are possible.
- Failure and recovery tests for timeout, retry, unavailable, stale, and malformed data cases.
- Frontend integration, accessibility, responsive, and state-behavior tests where UI changes.
- Correlation, redaction, and observability tests where applicable.

The happy path alone is not sufficient evidence.

## 11. Spec Kit Workflow

For every feature:

1. Create or update the assigned `user-story.md`.
2. Run `speckit specify`.
3. Resolve important ambiguities with `speckit clarify`.
4. Create the implementation plan with `speckit plan`.
5. Generate the feature checklist.
6. Create executable work items with `speckit tasks`.
7. Run `speckit analyze` before implementation.
8. Implement only after the specification, plan, checklist, tasks, and analysis are ready.
9. Run `speckit converge` after implementation to identify any remaining work.
10. Do not start implementation while required clarifications or guardrails remain unresolved.

During specification and planning, do not modify application code, migrations, configuration, or tests.

## 12. Market Data References

For Market Data stories, also read:

- `contracts/services/market-data-service.md`
- `contracts/services/api-gateway.md`
- `contracts/services/frontend.md`
- `docs/frontend/handoffs/market-data.md`
- `specs/001-frontend-integration-contract/contracts/ux-state-contract.md`
- `specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md`
- `docs/userstories/market-data/MD-US-001.md`

Read POC flow or POC source files only when the assigned story explicitly references them.

## 13. Feature-Specific Authority

When documents conflict, use this order:

1. Approved project constitution and architecture contracts.
2. Assigned user story and clarified feature requirements.
3. Approved service and Gateway contracts.
4. Feature `spec.md`.
5. Feature `plan.md`.
6. Feature `tasks.md`.
7. Existing implementation and POC behavior.

Do not silently follow an older implementation when it conflicts with an approved contract.

## 14. Completion Expectations

Before reporting completion:

- Verify the requested behavior.
- Run applicable tests and builds.
- Report pre-existing failures separately.
- Confirm no unrelated files or services were changed.
- Confirm no secrets or sensitive data were introduced.
- Link relevant files and verification evidence.
