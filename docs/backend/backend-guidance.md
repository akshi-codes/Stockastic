# Stockastic Backend Development Guidance

**Audience:** Backend developers, reviewers, and coding agents  
**Applies to:** Backend services and backend-related implementation tasks  
**Status:** Project development guidance

This document defines the backend conventions that must be considered for every
backend story. It is intended to be read together with the project constitution,
the approved requirements, the assigned `user-story.md`, and the applicable Spec
Kit artifacts.

## 1. How to Use This Guidance

- The project constitution and approved feature decisions take precedence over this
  document.
- The assigned story defines the required behavior and scope.
- This document defines the backend implementation and verification constraints.
- If the story, existing code, schema, and this guidance conflict, do not silently
  choose an interpretation. Record the conflict in the story or plan and obtain a
  decision.
- Keep changes limited to the assigned story and service unless the approved plan
  explicitly requires shared infrastructure changes.

For Spec Kit work, use this document during `specify`, `plan`, `tasks`, and
`implement`. The plan must record the applicable guardrail checks and any approved
exceptions before implementation begins.

## 2. Java Runtime Baseline

- Every backend service, build pipeline, and supported deployment environment must
  target Java 21 LTS.
- Java 25 is not a supported backend baseline. Reconsidering it requires a future
  approved architecture decision that records ecosystem, deployment, and migration
  compatibility evidence.

## 3. Service and Data Ownership

- The API Gateway is the only public HTTP and WebSocket entry point.
- Each service owns its business rules, entities, schema, migrations, and durable
  records.
- A service must not read or write another service's database schema or tables.
- Cross-service communication must use approved versioned APIs or authenticated
  internal events.
- The Gateway and service discovery layer must not own business data.
- Domain business rules must remain in the owning service, not in controllers,
  repositories, UI code, or integration adapters.
- DTOs and entities must not be treated as cross-service contracts without explicit
  contract approval.

## 4. Layered Architecture

Use the following flow for persistence-backed request handling:

```text
Controller -> Service -> Repository
```

- Controllers must never call repositories directly.
- Controllers must remain thin and delegate business logic to the service layer.
- Services own business validation, authorization decisions that require resource
  data, state transitions, orchestration, and transaction boundaries.
- Repositories are persistence-focused and must not contain business validation,
  ownership checks, authorization logic, or state transition rules.
- Services may call approved external clients or publish approved events when the
  story requires it.
- The service package must contain an `impl` folder for service implementations.
- Do not introduce a new architectural layer or bypass an existing layer without an
  approved plan decision.

A typical service package layout is:

```text
<service>/src/main/java/<base-package>/
├── controller/
├── dto/
│   ├── request/
│   └── response/
├── entity/
├── exception/
├── mapper/
├── repository/
├── service/
│   └── impl/
└── config/
```

Use the existing service structure when one is already established. Do not move
unrelated classes merely to satisfy this layout.

## 5. Controllers, DTOs, and API Boundaries

- Use `@Valid` on controller request-body parameters to trigger DTO validation.
- Use `@Validated` for controller-level or method-level validation where required,
  including applicable path and query parameters.
- Never expose JPA entities directly from controller endpoints.
- Map incoming Request DTOs to entities or application inputs.
- Map outgoing entities or application results to Response DTOs.
- Controllers must return approved Response DTOs or approved response wrappers only.
- API-facing service methods may return API Response DTOs where that is the
  established application boundary; internal methods must never expose JPA entities
  outside the persistence boundary.
- Use the project's existing error response shape and HTTP status conventions.
- Do not expose stack traces, database details, internal class names, secrets, or
  sensitive business data in API responses.
- Public routes must use the approved Gateway path and contract version.
- Request and response contracts must be explicit, versioned where required, and
  documented in the relevant feature contract.

## 6. Validation

- Enforce input validation on Request DTOs with Jakarta Validation annotations such
  as `@NotNull`, `@NotBlank`, `@Size`, `@Positive`, `@DecimalMin`, and `@Pattern`.
- Validate business rules in the service layer after DTO validation.
- Validate ownership, role, lifecycle state, limits, and cross-field rules in the
  service layer.
- Do not rely on frontend validation for security or correctness.
- Validation messages must be actionable without revealing sensitive information.
- Boundary values, malformed input, duplicate input, missing resources, and invalid
  state transitions must have explicit tests.

## 7. Service Layer and Transactions

- Manage transactions strictly in the service layer.
- Do not apply `@Transactional` to controllers or repositories.
- Use `@Transactional(readOnly = true)` for read-only service operations where
  appropriate.
- A transaction must cover the complete business operation that must succeed or fail
  atomically.
- Financial state changes and their required ledger/outbox writes must be atomic.
- State transitions must be explicit and validated by the service layer.
- Do not put business logic in entity setters merely to bypass service-level rules.
- Avoid circular service dependencies; use approved contracts or events when a
  workflow crosses service boundaries.

## 8. Repository and Persistence

- Use JPA entities and Spring Data JPA repositories for persistence.
- Do not use `JdbcTemplate` unless an explicit architecture exception is approved.
- Prefer derived Spring Data JPA repository methods where practical.
- Use `@Query` only when a derived method is unsuitable or the query is too complex
  and requires explicit SQL.
- Keep repository interfaces persistence-focused only.
- Repositories must not perform business validation, authorization, ownership checks,
  financial calculations, or lifecycle transitions.
- Avoid returning unbounded collections; use approved pagination and bounded queries.
- Use explicit fetch and projection strategies where needed to avoid accidental lazy
  loading or entity serialization.
- Do not modify unrelated persistence mappings as part of a story.

## 9. Constants and SQL Constants

- Store reusable constants in the relevant module's `Constants.java`.
- Store custom SQL query strings in that module's `repository/SqlConstants.java`.
- Use `SqlConstants` only for explicit `@Query` or native SQL statements.
- Derived Spring Data JPA methods do not require SQL constants.
- Do not move JPA table names, column names, or join-column names into
  `Constants.java` merely to centralize strings.
- Avoid large global constants classes; constants belong to the narrowest applicable
  module.

## 10. Mapping

- Keep mappers dedicated to DTO/entity or application-model conversion.
- Mappers must not contain validation, authorization, persistence calls, financial
  calculations, or business rules.
- Define null and partial-update behavior explicitly.
- Do not map sensitive fields into responses unless the story and contract explicitly
  allow it.
- Ensure response mapping does not trigger unintended lazy loading or leak internal
  persistence details.

## 11. Exceptions and Error Handling

- Throw specific custom business exceptions instead of generic runtime exceptions.
- Use appropriate exceptions for missing resources, invalid state, validation,
  authorization, conflict, idempotency, and dependency failures.
- Handle thrown exceptions centrally through the project's `@RestControllerAdvice`
  class, such as `GlobalExceptionHandler.java`.
- Preserve the existing error response shape, stable error code, safe message,
  timestamp, path, and correlation ID conventions.
- Do not catch and silently discard exceptions.
- Do not convert ambiguous financial outcomes into successful or retryable outcomes
  without reconciliation.
- Logs may contain diagnostic context but must not contain passwords, tokens, OTPs,
  KYC documents, full bank details, secrets, or unsafe provider payloads.

## 12. Dependency Injection

- Use constructor injection through Lombok `@RequiredArgsConstructor` where it is
  already supported by the project.
- Do not use field injection with `@Autowired`.
- Keep dependencies explicit and limited to the layer's responsibility.
- Avoid injecting repositories into controllers or injecting unrelated service
  internals into another service.

## 13. Security and Authorization

- Use `@PreAuthorize` on service methods when role or permission enforcement can be
  expressed clearly through method security.
- Ensure method security is enabled and covered by tests.
- Do not duplicate simple role checks manually when `@PreAuthorize` expresses them
  clearly.
- Resource ownership, account status, KYC state, lifecycle state, and other checks
  requiring loaded data must still be enforced in the service layer.
- Server-side authorization must remain effective even when the frontend hides a
  control.
- Do not trust client-provided user IDs, roles, account IDs, or ownership claims.
- Secrets and runtime settings must be externalized and must not be committed or
  returned to clients.
- Sensitive operations must have appropriate audit evidence and safe redaction.

## 14. Financial and Workflow Correctness

These rules apply to orders, wallet operations, reservations, holdings, ledgers,
settlement, automation, and any workflow with financial impact:

- Use decimal-safe arithmetic and explicit currency and quantity precision.
- Available funds and available shares must never become negative.
- Reservation, commit, release, settlement, and reconciliation operations must be
  idempotent.
- Require an idempotency key or equivalent stable identifier for money, order, and
  automation commands where applicable.
- Never blindly retry a non-idempotent mutation.
- A timeout or ambiguous response must be reconciled before another mutation is
  attempted.
- Trading owns order orchestration; Portfolio owns wallet, reservations, holdings,
  P&L, ledger, and settlement data according to the approved contracts.
- Browser or display WebSockets must never trigger money or order mutations.
- State changes must be auditable with actor, action, target, timestamp, outcome,
  correlation data, and schema version without sensitive payloads.

## 15. Database Migrations

- Inspect the existing schema before creating a migration.
- Create a new migration only when the existing schema cannot safely support the
  story; record the reason in the plan or review evidence.
- Never modify an already-applied migration.
- Migrations must affect only the owning service schema.
- Include constraints, indexes, precision, status fields, and rollback or backout
  considerations appropriate to the story.
- Test migrations against a clean database and an upgrade path where applicable.
- Do not introduce schema changes solely to simplify code when the existing schema
  already supports the approved behavior.

## 16. Observability and Operations

- Propagate correlation IDs across Gateway, service, internal request, event, and job
  boundaries.
- Use structured logs with safe, actionable context.
- Do not log secrets, credentials, personal documents, OTPs, full bank details, or
  private financial payloads.
- Add health/readiness, metrics, or job outcome evidence where the story affects
  runtime operations.
- Record audit events for required state-changing, security-sensitive, administrative,
  and financial actions.
- Make retry, failure, poison-event, reconciliation, and operator recovery behavior
  observable without exposing sensitive payloads.

## 17. Testing and Verification

Every backend story must identify and implement the applicable evidence:

- Unit tests for validation, business rules, calculations, and state transitions.
- Integration tests for service, repository, transaction, and database behavior.
- Contract tests for public Gateway and approved internal API/event contracts.
- Security tests for authentication, roles, permissions, and resource ownership.
- Idempotency and concurrency tests for financial or duplicate-sensitive operations.
- Migration tests for clean installation and upgrade behavior where applicable.
- Failure tests for validation, unauthorized access, missing resources, conflicts,
  dependency failure, timeout, retry, and recovery behavior.
- Audit, correlation, and redaction verification where required.

The implementation is not complete when only the happy path works.

## 18. Spec Kit Guardrail Process

For each assigned backend story:

1. Create `user-story.md` from the approved user-story template.
2. Preserve the original backlog story ID, ownership, dependencies, priority, and
   traceability.
3. Link this guidance document from `user-story.md`.
4. During `speckit.specify`, use `user-story.md` as the requirements input and this
   document as mandatory backend context.
5. During `speckit.plan`, record the applicable guardrails, architecture decisions,
   migration impact, security impact, and required evidence.
6. Do not begin implementation while a required guardrail is unresolved or an
   exception is unapproved.
7. During `speckit.tasks`, create explicit tasks for guardrail verification and the
   required tests.
8. During implementation, keep the change scoped to the story and owning service.
9. Before completion, attach verification evidence and record any approved exception.

## 19. Guardrail Exceptions

An exception is allowed only when it is necessary for the approved story and is
recorded in the feature plan or review record with:

- The exact guardrail being excepted
- The reason it cannot be followed
- The risk and compensating control
- The approving owner or reviewer
- The expiry, removal, or follow-up date

Do not weaken a guardrail silently in code or in a generated Spec Kit artifact.

## 20. Backend Review Checklist

- [ ] Controller does not call a repository directly.
- [ ] Service implementation is under the required `service/impl` package.
- [ ] Request DTO validation and `@Valid` u sage are present.
- [ ] JPA entities are not exposed through API responses.
- [ ] Business logic and ownership checks are in the service layer.
- [ ] Transactions are placed in the service layer.
- [ ] Repository code is persistence-focused only.
- [ ] Exceptions use the central error handler and approved error shape.
- [ ] Authorization and resource ownership are tested.
- [ ] Migration necessity and ownership are reviewed.
- [ ] Idempotency, retry, concurrency, and financial invariants are covered where applicable.
- [ ] Logs, audit events, correlation IDs, and redaction are covered where applicable.
- [ ] Required unit, integration, contract, security, and migration tests pass.
- [ ] No unrelated service or shared infrastructure changes were introduced.
