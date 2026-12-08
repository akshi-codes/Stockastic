# ID-US-001 - Register an investor account

## Story Metadata and Traceability

- Epic/capability: Investor Registration and Authentication
- Sprint/status: Sprint 1 / To Do
- Priority/estimate: Medium / 5 points
- Owner(s): Akshay, Naveen
- Owning service: Identity
- Backlog source: [ID-US-001 in backlog.md](../../planning/backlog.md#id-us-001--register-an-investor-account)
- Plan source: [Stockastic delivery plan](../../planning/plan.md)
- Requirements source: [Project requirements](../../requirements/PROJECT-REQUIREMENTS.md#61-registration-authentication-and-account-lifecycle)
- Contract source: [Identity Service contract](../../../contracts/services/identity-service.md) and [consolidated API contracts](../../../contracts/consolidated-api-contracts-v1.md)
- Template source: [userstory-template.md](../../templates/userstory-template.md)
- Guidance source: [promt.md](../../templates/promt.md)
- Last reviewed: 2026-09-11
- Additional developer requirements: Follow the Stockastic specification-first workflow; keep Identity data service-owned; expose the public flow through the approved Gateway boundary; do not begin implementation from this story alone.

## User Story

As a visitor,
I want the platform to register an investor account,
so that I can begin the investor onboarding journey with a valid Identity account.

## Scope

Repository: Stockastic
Module: Identity Service
Frontend: Registration form and validation/error states through the Gateway
Backend: Identity Service registration endpoint, validation, uniqueness, password hashing, and account-state initialization
Database: Identity-owned users, credentials, account status, KYC status, and registration consent records
External Services: API Gateway; no external service call is required to create the account

## Functional Flow

1. A visitor reviews the required terms and privacy information and submits the registration fields and consent records.
2. Identity validates required fields, consent, email/mobile formats, and password policy on the server.
3. Identity checks natural uniqueness of the email and mobile identity; a duplicate returns a non-sensitive conflict without creating a second user.
4. Identity adaptively hashes the password, stores the new investor and consent records, and initializes the account as `ACTIVE` with KYC status `NOT_SUBMITTED`.
5. The service returns a safe success response without password material or refresh credentials.

## Preconditions and Postconditions

### Preconditions

- The visitor can access the public registration experience.
- The current terms and privacy consent versions are available for presentation and submission.
- The Identity service and its owned persistence boundary are available.
- No existing account owns the normalized submitted email or mobile identity.

### Postconditions

- On success, exactly one investor account is created with the configured active account state and `NOT_SUBMITTED` KYC state, and the accepted consent is recorded.
- On validation failure, conflict, rate limit, timeout, or dependency failure, no partial account or consent record is presented as successfully created.
- A retry after an ambiguous result must resolve against the authoritative account identity and must not create a second account.

## Business Rules and Invariants

- Required registration fields, consent, email/mobile formats, and password policy are validated server-side even when the frontend validates them first.
- Email and mobile identity are normalized before uniqueness checks; duplicate registration is a safe conflict and does not create a second user.
- Password material is adaptively hashed and is never returned, logged, or stored in client-visible state.
- A newly registered investor starts in the configured active account state with KYC status `NOT_SUBMITTED`.
- Identity owns account, credential, role, lifecycle-status, KYC-state, and consent records; no cross-service schema write is permitted.

## API Contract

### Endpoint

POST /api/v1/identity/auth/register

Access: Public and rate limited.

### Request

```json
{
  "email": "investor@example.com",
  "mobile": "+919876543210",
  "password": "<password>",
  "fullName": "Asha Rao",
  "consents": [
    { "consentType": "TERMS_OF_SERVICE", "documentVersion": "2026-08" },
    { "consentType": "PRIVACY_NOTICE", "documentVersion": "2026-08" }
  ]
}
```

### Success Response

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "NOT_SUBMITTED"
}
```

HTTP status: `201 Created`.

### Error Response

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "The request contains invalid fields.",
  "fieldErrors": [
    {
      "field": "fieldName",
      "code": "REQUIRED",
      "message": "Field-specific validation message."
    }
  ],
  "correlationId": "correlation-id",
  "retryable": false,
  "details": {}
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `status`: HTTP status code.
- `code`: Stable, machine-readable error code.
- `message`: Safe, human-readable message with no secrets or internal details.
- `fieldErrors`: Optional field-level validation errors.
- `correlationId`: Identifier for support and diagnostics.
- `retryable`: Whether the client may safely offer a retry.
- `details`: Optional non-sensitive, contract-approved context.

### Error Cases

- `400 Bad Request`: Required fields, consent, email/mobile format, password policy, or request shape is invalid.
- `401 Unauthorized`: N/A; registration is a public operation.
- `403 Forbidden`: N/A; registration is not role-gated.
- `404 Not Found`: N/A; registration does not address a caller-selected resource.
- `409 Conflict`: Email or mobile identity is already registered; no second user is created.
- `429 Too Many Requests`: The public registration rate limit is exceeded.

## Frontend and Experience

- The registration experience is public and is reached through the canonical Identity route exposed by the Gateway.
- The form owns transient drafts and field validation state; it does not persist passwords, consent secrets, or domain records.
- Loading state disables duplicate submission and communicates progress without exposing sensitive values.
- Success state confirms account creation and provides the approved next step without claiming KYC completion or login unless the owning contract explicitly confirms it.
- Validation and conflict states identify safe corrective actions; error text must not reveal whether an unrelated account exists beyond the approved conflict behavior.
- The flow must support keyboard-complete operation, visible focus, associated field errors, non-color status cues, responsive 320 CSS pixel layouts, and 200% zoom.

## Database Changes

- Migration: Add the Identity-owned registration schema changes required by the approved Identity data model, including forward and rollback notes.
- Tables: Users/account identity, credentials, and registration consent records owned by the `identity` schema.
- Indexes: Unique constraints or indexes for normalized email and mobile identity.
- Seed data: None.

## Backend Behavior

- Controller boundary: Accept the public registration request, apply request-shape validation, correlation, safe error mapping, and the approved success status.
- Service behavior: Normalize identities, enforce registration rules, coordinate uniqueness and account creation atomically, hash the password, record consent, and initialize account/KYC state.
- Repository behavior: Read and write only Identity-owned records and enforce uniqueness with durable constraints.
- Transaction behavior: A duplicate, validation failure, or persistence failure must not leave a partial account or consent record.
- Error behavior: Use the shared safe error shape and stable error codes; never expose stack traces, internal database details, password material, or tokens.

## Integrations and Dependency Behavior

- Public traffic enters through the API Gateway and uses the approved versioned Identity registration contract.
- Registration has no required Portfolio, Market Data, Trading, or KYC-review write.
- If the Identity persistence boundary is unavailable or a timeout leaves the outcome ambiguous, the client must show an unknown/retry state and resolve against authoritative account identity before retrying.
- Any account-created notification is outside this story unless an approved Identity event contract and owner are added during planning.

## Observability and Operations

- Propagate a safe correlation identifier through the request and include it in error responses and diagnostic evidence.
- Record structured success, validation, duplicate, rate-limit, and dependency-failure outcomes without passwords, tokens, full consent payloads, or other sensitive data.
- Expose service health/readiness evidence sufficient to distinguish an unavailable Identity dependency from an invalid registration request.
- Verification evidence must show duplicate prevention, safe redaction, and no partial account creation after failure.

## Security

- Token or session type: No token is returned by registration; any session behavior must follow the approved Identity authentication contract.
- Required permissions: Public visitor access, subject to rate limiting.
- Ownership rules: Identity owns the account, credentials, status, role, KYC state, and consent records.

### Authentication and Authorization

- Access classification: Public
- Authentication behavior: No authentication is required; the Gateway exposes the canonical route and applies the public rate limit.
- Authorization behavior: Identity validates the registration request and creates only a new investor account.
- Unauthorized behavior: Not applicable to this public operation; malformed or policy-invalid requests receive safe validation errors.
- Forbidden behavior: Not applicable to this public operation.

## Acceptance Criteria

- **AC-001**: Given a visitor submits missing or invalid required fields, consent, email/mobile data, or password data, when registration is processed, then the request is rejected with field-specific safe guidance and no account is created.
- **AC-002**: Given no account owns the normalized submitted identities, when a visitor submits valid registration details and required consent, then exactly one investor account is created in the configured active/`NOT_SUBMITTED` state and the visitor receives a safe `201 Created` result.
- **AC-003**: Given an account already owns the normalized email or mobile identity, when the visitor submits registration, then the service returns a non-sensitive conflict and creates no second account or partial consent record.
- **AC-004**: Given a valid registration is accepted, when the result is inspected, then password material is adaptively hashed, absent from the response and logs, and no refresh credential is exposed.
- **AC-005**: Given a timeout, dependency failure, duplicate submission, or retry occurs, when the outcome is resolved, then the user sees an honest recoverable state and the system does not create duplicate account effects.

## Tests

- Unit tests: Registration DTO validation, consent and password-policy validation, normalization, password hashing, and initial account-state rules.
- Integration tests: Successful persistence, unique email/mobile enforcement, duplicate-registration rollback/no-second-user behavior, and safe response redaction.
- Contract tests: `POST /api/v1/identity/auth/register` request/response, validation errors, duplicate conflict, correlation ID, rate-limit behavior, and no-secret guarantees.
- Acceptance evidence: Map each automated or manual result to AC-001 through AC-005; include responsive, keyboard/focus, redaction, migration, concurrency, and failure-recovery evidence where applicable.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- The Identity specification defines the authoritative registration fields, consent rules, account states, and security policy.
- Natural uniqueness is evaluated using the normalized email and mobile identities.
- `ACTIVE` and `NOT_SUBMITTED` are the configured initial account and KYC states for a successfully registered investor.

### Dependencies

- `ID-SPEC-001`
- `PLAT-005`, `PLAT-006`, `PLAT-008`, and `PLAT-011`
- Identity-owned schema and migration conventions
- API Gateway public route and rate-limit configuration

### Environment Configuration

- Variable or setting: Identity database connection, password-hashing configuration, and registration rate limit.
- Required value/source: Environment-specific service configuration and approved secret store; exact names follow the Identity Service configuration contract.
- Local development behavior: Use the repository’s local Identity Service profile and service-local environment configuration.
- Secret handling: Never commit database credentials, hashing secrets, passwords, tokens, or private environment files; never return password material or refresh credentials.

## Out of Scope

- Login, refresh, logout, password change, or session management.
- KYC submission, verification, review, or approval.
- Portfolio, wallet, trading, notification, or market-data records.
- Email/mobile verification workflows unless separately specified.

## Risks, Decisions, and Clarifications

- Risk: A timeout after persistence can make the visitor unsure whether an account exists. Mitigation: resolve retries using normalized identity and authoritative state before creating anything again.
- Risk: Duplicate checks performed only in application code can race. Mitigation: enforce durable Identity-owned uniqueness and test concurrent submissions.
- Decision: Registration is public and rate limited; it is not role-gated or KYC-gated.
- Decision: The approved contract defines the `201` response as a safe receipt containing only `userId`, `role`, `accountStatus`, and `kycStatus`; it never exposes password material, tokens, or raw consent payloads.
- Decision: Current consent document versions are externalized through Identity consent-policy configuration and are required for both local and database-profile acceptance runs.

## Readiness and Completion

### Definition of Ready

- Backlog owner, sprint, priority, dependencies, owning service, acceptance outcomes, and source contracts are identified.
- Required registration fields, initial states, uniqueness, security, error, and ownership rules are approved or explicitly marked for planning confirmation.
- The public route, Gateway boundary, and out-of-scope behavior are bounded.

### Definition of Done

- All AC-001 through AC-005 have linked passing evidence.
- Identity-owned persistence, uniqueness, hashing, safe errors, correlation, and failure recovery are verified.
- Responsive/accessibility and sensitive-data redaction checks pass for the registration experience.
- Migration, rollback/backout, contract compatibility, and known limitations are documented.

## Implementation Notes

- T1 — Define the registration boundary, inputs/outputs, error codes, ownership, and exclusions.
- T2 — Add the Identity-owned migration, constraints, indexes, precision/status fields, repository queries, forward/rollback notes, and representative fixtures.
- T3 — Implement server-side validation, uniqueness, adaptive password hashing, and initial account state.
- T4 — Integrate through the approved Gateway/internal contracts with validation, safe retry behavior, correlation, and dependency-degraded handling as applicable.
- T5 — Wire the approved API into the React registration flow with loading, validation, error, and success states.
- T6 — Link unit, integration, contract, security, concurrency/idempotency, and end-to-end evidence to each acceptance criterion.
