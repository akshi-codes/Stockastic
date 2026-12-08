# Feature Specification: Create Portfolio Account and Wallet

**Feature Branch**: `feature/PF-US-001-create-portfolio-account-wallet`

**Created**: 2026-09-11

**Status**: Draft

**Input**: Approved requirements source: `docs/userstories/portfolio-service/PF-US-001.md`

## Story Traceability and Constraints

- **Story ID**: PF-US-001
- **Primary actor**: Authenticated investor
- **Outcome**: One investor identity has one protected Portfolio account and one wallet for later Portfolio-owned financial workflows.
- **Owning service**: Portfolio Service
- **Owned persistence boundary**: `portfolio`
- **Priority / estimate**: Medium / 5 points
- **Primary dependency**: ID-US-001 - Register an investor account
- **Other dependencies**: PF-SPEC-001, PLAT-005, PLAT-006
- **Additional developer requirements**: None supplied beyond the approved story and the provided ID-US-001 reference.
- **Tracker note**: The live tracker is unavailable in this workspace. Sprint, status, and owners must be confirmed against the approved live tracker before release.

The approved PF-US-001 document is the primary requirements source. The repository planning files are the versioned planning baseline. The ID-US-001 reference is an upstream contract reference only; this feature does not change Identity behavior.

## Clarifications

### Session 2026-09-11

- Q: Select the PF-US-001 creation boundary. → A: Authenticated Identity-triggered internal contract.
- Q: Confirm the PF-US-001 v1 currency model and configured currency value. → A: INR-only v1 with a configured INR service currency.
- Q: Confirm behavior for an existing Portfolio account without a wallet. → A: Fail safely with an integrity conflict and require explicit operator reconciliation; perform no automatic repair.

### Session 2026-09-18

- Q: Decide whether the existing `/portfolio/wallet` capability may be enabled without a published response schema. → A: Keep the wallet experience conditionally scoped and gated until Portfolio publishes the approved versioned response schema; do not infer fields or behavior.
- Q: Confirm ownership of the approved wallet read response schema. → A: Portfolio publishes the authoritative versioned schema; the API Gateway routes it without defining or reshaping business fields.
- Q: Confirm ownership of wallet availability and freshness meanings. → A: Portfolio’s approved response/error contract supplies authoritative state and freshness semantics; the frontend only presents them.
- Q: Confirm the meaning of an absent or incomplete wallet result. → A: Portfolio defines any legitimate empty semantics in the approved contract; account-without-wallet or conflicting-wallet conditions remain safe integrity failures requiring reconciliation, with no frontend creation or repair.
- Q: Confirm the browser mutation scope for PF-US-001. → A: No browser mutation, creation, or repair; the frontend scope is read-only and any future mutation requires separate approval and safety controls.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Establish the investor Portfolio foundation (Priority: P1)

As an authenticated investor, I want the platform to create or retrieve my Portfolio account and wallet, so that Portfolio-owned financial workflows have one protected account and wallet to use.

**Why this priority**: This is the account and wallet ownership foundation required by PF-US-002, PF-US-003, and later Portfolio workflows. It must be correct before any workflow can reserve, move, or report financial state.

**Independent Test**: Using a valid synthetic investor identity, run the approved create/retrieve operation from an empty Portfolio state, repeat it, and run simultaneous requests. Verify that the same authoritative account-wallet pair is returned or safely reported, balances are initialized correctly, and no unauthorized or duplicate state is created.

**Acceptance Scenarios**:

1. **Given** an authenticated valid investor identity with no Portfolio records, **when** the approved PF-US-001 create/retrieve operation completes, **then** exactly one Portfolio account and exactly one wallet are durably created for the logical `userId`, and a repeat returns the same authoritative result without creating another wallet. *(AC-001)*
2. **Given** a new Portfolio account is being created, **when** its wallet is initialized, **then** available and locked balances are zero, the currency is the configured service currency, and the caller cannot provide or override either balance or currency. *(AC-002)*
3. **Given** a request has missing, invalid, unauthorized, or mismatched identity, or persistence fails during creation, **when** Portfolio handles the request, **then** it returns the approved safe error and creates no unauthorized or partial account-wallet state. *(AC-003)*
4. **Given** two or more valid create/retrieve operations for the same investor run concurrently, **when** they commit against Portfolio persistence, **then** controls produce one account-wallet pair, return safe equivalent results or the approved duplicate response, and create no second wallet or duplicate financial effect. *(AC-004)*
5. **Given** Identity, persistence, or the approved contract boundary is unavailable, or a mutation response times out, **when** the operation is retried or reconciled, **then** Portfolio does not blindly repeat an unsafe mutation, exposes a correlation-linked safe failure or degraded result, and returns the authoritative existing outcome when it can be determined. *(AC-005)*

### User Story 2 - View the authoritative wallet result when a public contract is approved (Priority: P2)

As an authenticated investor, I want to view my Portfolio wallet through the approved application route when Portfolio and Gateway publish the required read contract, so that I can distinguish an authoritative zero balance from unavailable, delayed, stale, or not-yet-loaded information.

**Why this priority**: The approved PF-US-001 creation boundary is internal and must not become a browser mutation. A read-only wallet experience may provide user value only when the existing Gateway capability has an approved response schema and authorization behavior.

**Independent Test**: With an approved wallet response fixture, navigate to `/portfolio/wallet` as an authorized investor and verify Gateway-only loading, success, empty, zero, delayed, stale, unavailable, denied, and failure outcomes. Without that approved schema, verify the route is gated and no invented request or response behavior is exposed.

**Acceptance Scenarios**:

1. **Given** an authenticated investor and an approved versioned `GET /api/v1/portfolio/wallet` response schema, **when** the investor opens `/portfolio/wallet`, **then** the experience requests the approved Gateway capability only and presents Portfolio-owned identifiers, currency, balances, statuses, and timestamps without calculating or replacing them.
2. **Given** the approved wallet response reports a zero balance, **when** the wallet is rendered, **then** zero is presented as an authoritative value and is not confused with empty, unavailable, delayed, stale, or not-yet-loaded data.
3. **Given** the wallet capability is denied, unavailable, delayed, stale, or fails, **when** the investor views the route, **then** the experience shows the applicable safe state, preserves safe known data where permitted, provides an appropriate retry or support path, and does not expose internal URLs, stack traces, tokens, or sensitive payloads.
4. **Given** the Gateway route or response schema required for the wallet view is not approved, **when** the feature is reviewed, **then** `/portfolio/wallet` is marked as gated by the clarification below and no client-created wallet state or invented fields are included.

### Edge Cases

- A missing or malformed identity is rejected safely and creates nothing.
- A user who is not found, is inactive, or is not eligible under the approved Identity contract receives a safe dependency or eligibility result and receives no Portfolio records.
- An existing account without a wallet is treated as a data-integrity condition. The operation fails safely with an integrity conflict and requires explicit operator reconciliation; it performs no automatic repair.
- An existing wallet with conflicting currency or invalid balances fails safely and raises an operational reconciliation signal. Financial state is not overwritten.
- Persistence unavailability or transaction timeout returns the approved unavailable or dependency result. The service does not blindly retry an ambiguous create.
- A repeated request returns the same account-wallet outcome or the approved idempotent conflict result.
- An administrator cannot use administrative authority to claim investor ownership unless a separately approved administrative contract defines that behavior. No such contract is in scope.
- The approved wallet capability returns an undocumented, incompatible, or incomplete payload. The experience must fail safely and preserve the schema gap for owner clarification; it must not infer field names, balances, statuses, timestamps, freshness, or retry semantics.
- Wallet data is not yet loaded, is delayed, or is stale. These meanings remain distinct from zero and from an empty result.

## Requirements *(mandatory)*

### Scope

**Repository and module**: Stockastic monorepo; Portfolio Service and its approved Portfolio contract/specification artifacts.

**Backend capability**: Account and wallet creation/retrieval, ownership enforcement, transactional initialization, duplicate/concurrency protection, safe errors, correlation, audit integration, and verification.

**Persistence**: Only the Portfolio-owned `portfolio` boundary may be changed. Account and wallet records, ownership constraints, identifiers, precision, INR currency, and status belong to Portfolio. Cross-service schema writes and cross-schema foreign keys to Identity are prohibited; `userId` remains a logical identifier from the Identity contract.

**External boundaries**: Identity remains authoritative for investor identity and account state and invokes Portfolio through the approved authenticated internal contract. Any future public traffic must enter through the API Gateway; Portfolio must not access Identity persistence directly.

### Functional Requirements

- **FR-001**: The feature MUST support an authenticated investor workflow that creates or retrieves the investor's Portfolio account and wallet as one business operation.
- **FR-002**: Portfolio MUST derive ownership from the authenticated subject or authenticated service principal and MUST validate that identity at its own boundary and service layer. A caller MUST NOT choose an arbitrary `userId`, Portfolio account identifier, wallet identifier, role, balance, or currency to establish ownership.
- **FR-003**: For each authoritative Identity `userId`, Portfolio MUST maintain at most one Portfolio account and exactly one wallet owned by that account after successful creation. A valid existing pair MUST be retrieved rather than recreated.
- **FR-004**: A newly initialized wallet MUST use the configured INR v1 service currency and zero available and locked balances. The request MUST reject unknown fields and MUST not accept client-supplied opening balances, currency overrides, wallet status, or ownership identifiers.
- **FR-005**: Account creation and wallet creation, their uniqueness outcome, and the required audit outcome MUST succeed or fail as one transactional business result. Validation, authorization, dependency, or persistence failure MUST not leave a successful partial account-wallet state.
- **FR-006**: The feature MUST be safe under repeated requests, ambiguous responses, retries, and concurrent requests. It MUST return the existing authoritative result, or the approved duplicate/idempotency response, without creating a duplicate wallet or duplicate financial effect.
- **FR-007**: The feature MUST reject missing, invalid, mismatched, unauthorized, inactive, not-found, or otherwise ineligible identities according to the approved Identity contract, without exposing another investor's resource state.
- **FR-008**: PF-US-001 MUST use the approved authenticated Identity-triggered internal contract `POST /internal/v1/portfolio/account-wallet`. The contract requires `X-Internal-Service-Token`, `X-Correlation-Id`, and UUID `X-Idempotency-Key`, accepts only `identity-service`, and defines the request, response, replay, and failure semantics in the feature contract profile.
- **FR-009**: Browsers MUST NOT invoke PF-US-001 directly, create wallet state, or call an internal boundary. Any future browser access must use a separately approved Gateway `/api/v1` contract. The Identity-triggered internal call MUST use the approved authenticated service identity, correlation identifier, and mutation idempotency mechanism.
- **FR-010**: The approved contract MUST use explicit DTOs and safe responses. Responses MUST use approved identifiers and safe state only, camelCase JSON, UTC timestamps where applicable, and the correlation identifier; credentials, tokens, secrets, unrelated investor data, and sensitive payloads MUST never be returned.
- **FR-011**: Errors MUST use the common safe error envelope with a stable code, safe message, correlation identifier, retryability, and field-level errors or approved non-sensitive details where applicable. PF-US-001 maps validation, authentication, authorization, idempotency, integrity, dependency, and unexpected outcomes to the codes in the feature contract profile. Stack traces, SQL details, secrets, and sensitive payloads MUST not be exposed.
- **FR-012**: The feature MUST record the required Portfolio-owned state-changing audit outcome with permitted actor, approved action and target, outcome, reason classification, correlation/trace/request identifiers, and schema version, subject to the applicable PLAT-011 and audit-event-v1 alignment. Audit failure MUST NOT be hidden behind a successful financial mutation.
- **FR-013**: The feature MUST propagate or safely generate correlation, trace, and request identifiers across the approved Gateway or internal boundary, Portfolio processing, dependency calls, and audit records. Structured operational evidence MUST distinguish successful creation, retrieval or duplicate handling, validation, authorization, dependency, persistence, and transaction failures without sensitive payloads.
- **FR-014**: Portfolio persistence MUST enforce one-to-one account ownership, one wallet per account, non-negative balances, decimal-safe monetary precision, and bounded lookup support. Only the Portfolio-owned persistence boundary may be migrated or written for this feature.
- **FR-015**: Versioned persistence changes, if required, MUST support clean installation and upgrade from the existing Portfolio scaffold and audit foundation, preserve applied migration history, and use an approved forward corrective or backup-based rollback approach. Representative fixtures and evidence MUST use synthetic identifiers and zero balances only.
- **FR-016**: The feature MUST provide verification evidence mapped to AC-001 through AC-005, including request validation, ownership, currency and balance initialization, uniqueness and one-to-one constraints, transaction rollback, concurrency, retry/idempotency, contract behavior, safe errors, dependency failure, timeout ambiguity, audit, redaction, and integrity-gap handling.
- **FR-017**: The browser MUST NOT invoke `POST /internal/v1/portfolio/account-wallet`, access Portfolio persistence, create or initialize wallet state, or treat a local mutation as authoritative. Account/wallet creation remains an Identity-triggered internal Portfolio operation.
- **FR-018**: The feature MAY include the existing `/portfolio/wallet` route only as a read-only experience backed by an approved versioned `GET /api/v1/portfolio/wallet` Gateway contract. The route remains conditionally scoped and gated until Portfolio publishes the approved versioned response schema. Portfolio owns that schema; the API Gateway routes it without defining or reshaping business fields. The frontend MUST NOT infer fields, route behavior, authorization rules, freshness semantics, or safe-error mappings.
- **FR-019**: When the wallet read contract is approved, Portfolio’s response/error contract MUST supply the authoritative availability and freshness semantics needed to distinguish loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded states. The frontend MUST only present those meanings, preserve Portfolio as authoritative for identifiers, currency, balances, statuses, timestamps, duplicate/retrieved results, and safe errors, and distinguish them with text or non-color cues.
- **FR-019a**: Portfolio MUST define any legitimate empty wallet result in the approved read contract. An account-without-wallet or conflicting-wallet condition MUST remain a safe integrity failure requiring explicit reconciliation; the frontend MUST not offer creation, repair, or balance mutation.
- **FR-020**: PF-US-001 includes no browser-triggered account/wallet creation, repair, or other wallet mutation. Any future mutation-capable action is outside PF-US-001 and requires a separately approved Gateway contract; if one is approved later, the experience MUST prevent duplicate submission while pending, preserve correlation-linked safe errors, surface the authoritative owner result, and never automatically replay an unsafe mutation after timeout or session recovery.
- **FR-021**: Wallet data, balances, identifiers, request metadata, credentials, and tokens MUST remain in ephemeral feature or screen state only. They MUST NOT be persisted in browser storage or Redux.
- **FR-022**: The wallet experience MUST follow approved Stockastic design tokens and Stockastic brand rules, use semantic structure and accessible names, support keyboard operation and visible focus, associate and announce errors/status changes, provide non-color status cues, respect reduced motion, and remain usable at 320 CSS pixels and 200% zoom.

### Contract and Decision Boundaries

The approved creation boundary for PF-US-001 is `POST /internal/v1/portfolio/account-wallet`,
triggered by the authenticated Identity service principal. The request contains only the
authoritative `userId`, `role=INVESTOR`, and `accountStatus=ACTIVE`; the response contains
approved opaque identifiers, configured INR, zero balances, safe statuses, timestamps, result,
and correlation. UUID `X-Idempotency-Key` is scoped to the Identity account-wallet operation and
logical `userId`; replay and mismatch semantics are defined in the feature contract profile.
The physical model is `portfolio.portfolio_account` plus `portfolio.wallet` with
`NUMERIC(19,2)` balances, `ACTIVE` account status, `HEALTHY` wallet status, and owner-schema
uniqueness constraints. Audit actions and repair behavior are defined in the same contract.

### Key Entities

- **Investor identity reference**: The stable logical `userId` and authenticated identity context supplied by Identity. Portfolio stores only the minimum logical reference needed for ownership and does not own credentials, account status, KYC state, or consent.
- **Portfolio account**: The Portfolio-owned account record that establishes the investor's Portfolio ownership boundary and is unique to the logical investor identity.
- **Wallet**: The single Portfolio-owned wallet for an account, with configured currency, zero initial available and locked balances, and approved lifecycle state.
- **Audit outcome**: The redacted, correlation-linked record of the state-changing create/retrieve outcome required by the applicable audit contract.

## Access and Ownership Rules

- Access is limited to the authenticated Identity service principal through the selected internal contract. The investor is represented by the authoritative logical `userId`; any future browser access requires a separately approved Gateway contract.
- The authenticated subject is the source of ownership. Client input cannot select an arbitrary investor, account, wallet, opening balance, or currency.
- Portfolio validates the user or service identity at its own boundary; Gateway routing alone is not authorization.
- ID-US-001 establishes the upstream investor identity and account state. Its documented initial `ACTIVE` account state and `NOT_SUBMITTED` KYC state are not modified by PF-US-001.
- Missing, invalid, or mismatched identity is rejected safely. No investor can read or create another investor's Portfolio through this feature.
- Portfolio exclusively owns the account and wallet records and their initialization. Identity owns user credentials, account state, KYC state, and consent. No service writes another service's schema.

## Preconditions and Postconditions

### Preconditions

- The caller or trigger has an authenticated Identity or service principal and a valid logical `userId`.
- The Portfolio persistence boundary is available in the selected environment.
- The configured INR v1 currency is known to Portfolio and is not supplied by the client.
- Required Gateway or internal authentication and correlation configuration is present.
- The Identity-triggered internal creation boundary, INR-only currency model/value, audit action,
  and explicit-reconciliation integrity-gap behavior are defined in the approved feature contract.

### Successful postconditions

- Exactly one Portfolio account exists for the investor.
- Exactly one wallet exists for that account.
- Available and locked balances are zero in the configured currency.
- Any returned result contains only approved identifiers and safe state, never credentials, tokens, or unrelated investor data.
- The result is durable, correlation-linked, and auditable through the Portfolio-owned audit boundary.

### Failure, retry, and timeout postconditions

- Validation, authorization, dependency, or persistence failure creates no unauthorized or partial account-wallet state.
- A retry after a successful but ambiguous response returns the existing authoritative result rather than creating another wallet.
- Concurrent requests produce one committed account-wallet pair; the losing request retrieves it or safely reports the approved duplicate result.
- An unresolved transaction outcome is not reported as a new successful financial state without lookup or reconciliation.

## Exclusions

The following are explicitly outside PF-US-001:

- Registration, login, refresh, logout, password, session, KYC, or consent behavior owned by Identity.
- Funding, withdrawal, OTP, reservations, holdings, ledger movements, settlement, P&L, or reports.
- Portfolio-to-Identity database reads or writes.
- Client-supplied balances, currency overrides, or wallet mutations during creation.
- Notifications, provider integrations, new brokers, new caches, and new events unless a separately approved contract explicitly adds one.
- Any new browser route, frontend business state, or Portfolio service demonstration unless separately linked and approved.
- Browser-driven account/wallet creation, direct calls to `/internal/v1/portfolio/account-wallet`, client-created wallet state, and any Gateway route or response schema not approved by the Gateway/Portfolio owners.
- The `/portfolio/wallet` experience until the clarification in FR-018 is resolved; the route may be described as a gated existing capability but its missing schema must not be guessed.
- Automatic repair of an account-without-wallet integrity condition; only explicit operator reconciliation is permitted.

## Dependencies and Assumptions

### Dependencies

- **ID-US-001**: Identity registration contract and Identity-owned investor account state.
- **PF-SPEC-001**: Approved Portfolio domain decisions and the selected PF-US-001 boundary.
- **PLAT-005**: Portfolio-owned persistence boundary, migration conventions, decimal/time/status conventions, clean-install and upgrade expectations.
- **PLAT-006**: Explicit DTOs, validation, common safe errors, and correlation propagation.
- **PLAT-011 and audit-event-v1 alignment**: Applicable audit and redaction behavior, using the existing Portfolio implementation alignment recorded by the approved feature contract.
- **API Gateway and internal-auth configuration**: Authenticated service-to-service access for the selected Identity-triggered boundary; any future public access requires a separately approved Gateway contract.
- **Frontend integration baseline**: Existing Gateway capability mapping, Portfolio handoff, frontend service contract, UX state contract, and approved design/accessibility guidance.
- **Portfolio wallet Gateway schema approval**: Required before the conditional `/portfolio/wallet` experience can be enabled. The current handoff names the route but states that balances and ledger schemas remain service-owned.

### Assumptions

- `userId` is a stable logical Identity identifier and is not a cross-schema foreign key.
- Portfolio v1 is INR-only with a configured INR service currency, injected from approved configuration and never from a client request.
- Account and wallet are created or retrieved as one business operation.
- Existing Portfolio scaffold code and schema/audit foundations are not evidence that PF-US-001 behavior is implemented.
- Identity remains the owner of user/account/KYC state; PF-US-001 consumes the approved Identity contract without changing Identity states.
- No PF-US-001 event or outbox trigger is approved; the selected boundary is an authenticated Identity-triggered internal contract. Any future event-based replacement requires separate approval of producer ownership, schema version, delivery, deduplication, replay, and failure semantics.
- Only safe idempotent retries are allowed. Timeout ambiguity requires lookup or reconciliation before another mutation.
- Local verification uses synthetic identifiers and no real credentials or personal data.
- No browser mutation contract is assumed for PF-US-001. The only potentially user-facing capability is the existing read-only wallet route, and it remains gated until its response schema is approved.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In all valid empty-state create/retrieve verification runs, exactly one Portfolio account and one wallet exist per investor identity, and 100% of repeats return the same authoritative pair or approved duplicate result.
- **SC-002**: In all new-wallet verification runs, 100% of wallets have zero available balance, zero locked balance, and the approved configured currency; 100% of client attempts to override these server-owned values are rejected or ignored according to the approved contract.
- **SC-003**: Across the approved concurrent-request test set, the duplicate account count, duplicate wallet count, and duplicate financial-effect count are all zero.
- **SC-004**: Across invalid identity, unauthorized, dependency failure, persistence failure, and timeout-ambiguity tests, 100% of outcomes are safe, correlation-linked, and free of unauthorized or partial account-wallet state.
- **SC-005**: 100% of applicable evidence items map to AC-001 through AC-005 and demonstrate ownership enforcement, transactionality, safe retry/recovery, audit/redaction, persistence constraints, and approved contract behavior.
- **SC-006**: 100% of account-without-wallet and conflicting-wallet integrity cases produce safe operational evidence for explicit reconciliation, with zero automatic balance mutations.
- **SC-007**: When the approved wallet read schema is available, 100% of wallet view outcomes classify loading, success, empty, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded states without presenting a non-authoritative client value as current.
- **SC-008**: 100% of frontend verification confirms browser requests use only the approved Gateway `/api/v1/portfolio/**` capability, never the internal account-wallet route, and no wallet data, identifiers, request metadata, credentials, or tokens are persisted in Redux or browser storage.
- **SC-009**: 100% of applicable wallet UI checks pass the approved semantic, keyboard, focus, announcement, non-color, reduced-motion, 320 CSS pixel, and 200% zoom requirements; if the response schema remains unapproved, the route remains gated and these checks are recorded as pending rather than simulated against invented data.

## Verification Approach

Evidence must map directly to AC-001 through AC-005:

- Unit evidence covers request validation, ownership, eligibility, configured currency, zero-balance initialization, and duplicate-result rules.
- Persistence/integration evidence covers unique investor/account ownership, one-to-one account/wallet constraints, transaction rollback, clean installation, and upgrade from the current scaffold.
- Concurrency evidence proves one account-wallet pair under simultaneous requests.
- Contract evidence covers the approved Gateway or internal boundary, correlation, safe response, duplicate behavior, authentication, authorization, and dependency errors.
- Security evidence proves arbitrary investor/account identifiers cannot bypass ownership and sensitive values do not appear in responses, logs, or diagnostics.
- Audit and redaction evidence proves the state change is recorded with safe metadata and correlation.
- Failure/recovery evidence covers timeout ambiguity, dependency unavailability, duplicate races, and the existing-account-without-wallet integrity condition.
- Manual evidence inspects migration output and ownership constraints using synthetic identifiers only.

Backend evidence maps to AC-001 through AC-005 as described above. Conditional wallet evidence must use only approved Gateway fixtures and service-owned response fields. It must verify Gateway-only routing, safe correlation-linked errors, state distinctions, no sensitive persistence, semantic accessibility, keyboard/focus behavior, non-color cues, reduced motion, 320 CSS pixel reflow, and 200% zoom. If the wallet response schema is not approved, record the gap as `NEEDS CLARIFICATION` and do not create substitute fixtures or field assumptions.
