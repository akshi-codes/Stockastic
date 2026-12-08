# Research: PF-US-001 Create Portfolio Account and Wallet

**Date**: 2026-09-11

**Sources**: PF-US-001 specification, Stockastic constitution, Portfolio Service
contract, API Gateway contract, frontend service contract, frontend guidance, Portfolio
handoff, UX state contract, Gateway capability mapping, PLAT-005/PLAT-006 guidance,
audit-event-v1 alignment, Portfolio Service scaffold README and migrations.

## Decision 1: Use an Identity-triggered authenticated internal boundary

**Decision**: Identity initiates PF-US-001 through an authenticated internal Portfolio
contract. No browser route or lazy-create public operation is added by this feature.

**Rationale**: This is the clarification selected for PF-US-001. It keeps Identity as
the authoritative owner of investor identity and account state, avoids client-supplied
ownership claims, and respects the explicit exclusion of a new browser route or
client-owned business state. Portfolio still authenticates and authorizes the caller
at its own boundary.

**Alternatives considered**:

- Lazy creation through a public Gateway route was rejected because it would add a new
  public contract and browser-facing scope that is not approved.
- A new event/outbox trigger was rejected because PF-US-001 approves no new event and
  the producer, delivery, deduplication, replay, and failure semantics are not approved.

## Decision 2: Use INR-only v1

**Decision**: Initialize every new wallet with the configured INR v1 service currency.
The currency is service-owned configuration and cannot be supplied by the caller.

**Rationale**: This is the clarification selected for PF-US-001 and aligns with the
current contract register and the project exclusion of multi-currency settlement.
It keeps the wallet invariant testable without introducing an FX provider, snapshots,
conversion rules, or additional audit surface.

**Alternatives considered**:

- A multi-currency wallet model was rejected because it would expand scope and require
  an auditable FX model that is not approved for v1.

## Decision 3: Do not automatically repair an account without a wallet

**Decision**: Treat an existing account without a wallet as an integrity conflict;
return a safe failure and create operator-visible reconciliation evidence. Do not
automatically create a wallet or mutate financial state.

**Rationale**: This is the clarification selected for PF-US-001. An invariant breach
  must not be hidden by an unapproved repair mutation, especially where a timeout or
  concurrent operation may leave the true outcome uncertain.

**Alternatives considered**:

- Automatically creating the wallet was rejected because it would silently repair a
  potentially ambiguous financial state and add an unapproved mutation policy.
- Returning the account as if the wallet were available was rejected because it would
  violate the one-account/one-wallet postcondition and mislead dependent workflows.

## Decision 4: Use owner-schema uniqueness plus one transaction

**Decision**: Model the account-to-investor and wallet-to-account relationships with
  Portfolio-owned uniqueness constraints and create both records in one transaction.
Use bounded lookup and safe duplicate handling after a uniqueness race.

**Rationale**: The constitution and story require no duplicate pair under retry or
  concurrency. The current scaffold has only the `portfolio` schema and audit table,
  so a new versioned Portfolio migration is necessary. Database constraints provide a
  durable final guard while the service layer owns eligibility, authorization, and
  outcome mapping.

**Alternatives considered**:

- Application-only duplicate checks were rejected because concurrent requests could
  pass the check before either write commits.
- Cross-schema foreign keys or Identity table writes were rejected by service/data
  ownership rules.
- A cache or broker lock was rejected because no new cache/provider/event is approved
  and it cannot replace the owner-schema uniqueness invariant.

## Decision 5: Reuse the existing local audit and correlation boundaries

**Decision**: Integrate the approved Portfolio mutation with the existing
`AuditEventService`, correlation context, safe redaction, and append-only audit
storage. The exact PF-US-001 action name remains an owner approval gate.

**Rationale**: The scaffold already provides Portfolio-local audit persistence and
correlation utilities, and its audit service is transaction-required with exceptions
propagated. Reuse preserves PLAT-011 alignment, prevents duplicate audit infrastructure,
and ensures a successful financial mutation cannot hide an audit failure.

**Alternatives considered**:

- A shared audit database or audit microservice was rejected by service ownership rules.
- A new event for creation was rejected because no PF-US-001 event is approved.
- Logging alone was rejected because logs do not provide the required durable audit
  outcome.

## Decision 6: Use the approved PF-US-001 contract addendum

**Decision**: Implement the concrete Identity-triggered operation from the feature
contract: `POST /internal/v1/portfolio/account-wallet`, Identity-only service
authentication, UUID `X-Idempotency-Key`, INR, `NUMERIC(19,2)` balances, `ACTIVE`
account status, `HEALTHY` wallet status, and the approved safe error/audit mappings.

**Rationale**: The repository-level internal-service, Portfolio, REST, audit, and
redaction contracts provide the shared rules. The feature contract records the
PF-US-001-specific operation without adding a public route or cross-service write.

**Alternatives considered**:

- A new root-level contract file was rejected to keep the feature decision in its
  existing contract profile and avoid a second source of truth.

## Decision 7: Keep the wallet frontend route conditional

**Decision**: Retain the existing `/portfolio/wallet` and
`GET /api/v1/portfolio/wallet` capability as a gated read-only experience. Do not enable
it or specify field-level behavior until Portfolio publishes the approved versioned
response schema, authorization behavior, empty semantics, availability/freshness
semantics, and safe error mapping.

**Rationale**: The Gateway mapping and Portfolio handoff identify the capability, while
the authoritative response fields remain Portfolio-owned and are not published in the
approved artifacts. The frontend must not invent a schema, calculate freshness, create
wallet state, or call the internal account-wallet operation.

**Alternatives considered**:

- Enabling the route from the capability name alone was rejected because it would invent
  response fields and validation behavior.
- Removing the existing route entirely was rejected because the approved handoff still
  identifies a Portfolio wallet view that can be enabled after owner approval.

## Decision 8: Portfolio supplies wallet state semantics

**Decision**: Portfolio’s approved response/error contract supplies authoritative
availability, freshness, empty, and safe-error meanings. The frontend only presents those
meanings using the shared UX state contract.

**Rationale**: Zero, unavailable, delayed, stale, and not-yet-loaded values must remain
distinct, but client-side timestamp or clock calculations would make the frontend a
source of financial/freshness business rules. Account-without-wallet and conflicting
wallet states remain Portfolio integrity failures requiring reconciliation.

**Alternatives considered**:

- Deriving delayed/stale values in the browser was rejected because Portfolio owns the
  authoritative state and the schema is not approved.
- Treating every missing wallet as an empty state was rejected because it could hide an
  integrity failure and invite unapproved repair.

## Decision 9: No browser mutation in PF-US-001

**Decision**: PF-US-001 includes no browser-triggered account/wallet creation, repair, or
other wallet mutation. Any future mutation requires a separate approved Gateway contract
and must prevent duplicate submission, preserve correlation-linked safe errors, surface
the owner result, and avoid unsafe automatic replay.

**Rationale**: The approved PF-US-001 operation is Identity-triggered through the internal
Portfolio boundary. This preserves Portfolio ownership and prevents the browser from
creating or asserting durable financial state.

**Alternatives considered**:

- Adding a lazy-create browser command was rejected because no approved public command or
  response schema exists.
- Treating a local optimistic mutation as success was rejected because Portfolio is the
  source of truth for durable financial state.

## Resolved research unknowns

- Actor and caller: authenticated Identity service principal initiating the operation.
- Currency: configured INR-only v1.
- Duplicate behavior: existing authoritative result or approved duplicate response;
  never a second wallet.
- Integrity gap: safe conflict plus explicit operator reconciliation; no automatic
  repair.
- Persistence owner: Portfolio `portfolio` boundary only.
- Public/UI scope: conditional read-only wallet view only; it remains gated until the
  Portfolio-owned public response contract is approved.
- Wallet schema owner: Portfolio; Gateway routes without reshaping business fields.
- Wallet state semantics: Portfolio response/error contract; frontend presentation only.
- Browser mutation scope: none for PF-US-001.

The PF-US-001 contract and schema decisions are now recorded in the feature contract
profile and are the implementation source of truth for this story.
