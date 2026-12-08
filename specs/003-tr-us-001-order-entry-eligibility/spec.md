# Feature Specification: TR-US-001 Order-Entry Eligibility Guard

**Feature Branch**: `service/trading-service`

**Created**: 2026-09-16

**Status**: Draft

**Input**: User description: "Define the implementation-ready feature specification for TR-US-001 - Validate User and Stock Eligibility for Order Entry using the approved Trading user story and repository contracts."

**Primary requirements source**: [TR-US-001](../../docs/userstories/trading-service/TR-US-001.md)

**Owning service**: Trading Service

**Story traceability**: TR-US-001; TR-SPEC-001; OR-001; PLAT-006; ID-US-001; MD-US-001

## Clarifications

### Session 2026-09-17

- Q: What internal Identity eligibility route is approved for Trading? → A: `GET /internal/v1/identity/users/{userId}/eligibility`
- Q: What fields are approved for the Identity eligibility response? → A: `userId`, `role`, `accountStatus`, `kycStatus`, `tradingEligible`, `reviewRequired`
- Q: What Identity status values are approved for eligibility evaluation? → A: `role=INVESTOR`; `accountStatus=ACTIVE` required, with `BLOCKED`, `DELETED`, `INACTIVE`, or `PENDING` rejected; `kycStatus` is `NOT_SUBMITTED`, `PENDING`, `APPROVED`, `REJECTED`, or workflow-only `PENDING_REVIEW`, with only `APPROVED` accepted; `tradingEligible` is boolean; `reviewRequired` is boolean and non-authoritative.
- Q: What Market Data route and response fields are approved for stock eligibility? → A: `GET /internal/v1/market/stocks/{stockId}/eligibility`; `stockId`, `exists`, `active`, `supported`, `tradable`, `freshness`
- Q: What dependency authentication, correlation, retry, freshness, and error behavior is approved? → A: Identity-issued short-lived `X-Internal-Service-Token` for `trading-service`; preserve `X-Correlation-Id`; configured timeouts with at most one retry for retryable transport failures; accept `LIVE` or `DELAYED` freshness and reject `STALE` or `UNAVAILABLE`; map known business 4xx outcomes safely, dependency timeout/connection/malformed/5xx to retryable `503`, and never invent `409`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Preview an eligible order (Priority: P1)

As an authenticated investor, I want the platform to verify my current trading eligibility and the selected stock before showing order-entry results, so that I can continue only when the account and instrument satisfy the approved rules.

**Why this priority**: This is the required safety gate before order preview and the reusable prerequisite for later order submission.

**Independent Test**: Submit a valid Gateway-routed preview request for an authenticated investor whose Identity state is eligible and whose canonical stock is active, supported, and tradable. The existing OR-001 preview result is returned and no order or reservation is created.

**Acceptance Scenarios**:

1. **Given** an authenticated investor with `accountStatus=ACTIVE`, `kycStatus=APPROVED`, and `tradingEligible=true`, **when** the investor previews an order for a valid canonical `stockId`, **then** the platform validates Identity first, validates the stock with Market Data, and continues to the approved OR-001 preview flow.
2. **Given** both dependency decisions are current and positive, **when** the preview completes, **then** the response is the approved preview contract and does not claim that an order was persisted, submitted, reserved, or accepted for execution.

### User Story 2 - Explain account or stock ineligibility safely (Priority: P1)

As an investor who cannot currently trade, I want an actionable and safe explanation, so that I understand why order entry cannot continue without learning sensitive account or provider details.

**Why this priority**: A deterministic business rejection prevents unsafe order flow and distinguishes a user-actionable condition from a platform outage.

**Independent Test**: Exercise every approved ineligible account state and every stock rejection state through the preview boundary, then assert the stable status/code, safe message, correlation ID, and absence of all order-side effects.

**Acceptance Scenarios**:

1. **Given** Identity reports a blocked, inactive, deleted, pending, non-investor, non-approved-KYC, or `tradingEligible=false` subject, **when** the subject requests a preview, **then** Trading returns `403 TRADING_ACCOUNT_INELIGIBLE`, does not call Market Data where the account decision already rejects the request, and creates no order, reservation, outbox event, or Portfolio call.
2. **Given** Identity approves the subject but Market Data reports a missing, inactive, unsupported, or non-tradable stock, **when** the subject requests a preview, **then** Trading returns the approved safe stock rejection (`403 STOCK_NOT_TRADABLE` or the contract-required `404 STOCK_NOT_FOUND`) and creates no order or reservation.

### User Story 3 - Fail closed when eligibility cannot be trusted (Priority: P1)

As an investor, I want the platform to tell me when eligibility cannot be checked, so that I can retry a read-only preview without the platform treating an uncertain result as approval or rejection.

**Why this priority**: A dependency outage or malformed response must never permit an order path to proceed and must not misclassify an operational failure as a permanent business decision.

**Independent Test**: Use contract-faithful Identity and Market Data doubles to produce timeout, unavailable, malformed, null, stale, contradictory, and invalid-contract responses. Assert a distinct retryable `503` result, preserved correlation context, and no side effects.

**Acceptance Scenarios**:

1. **Given** Identity or Market Data is unavailable, times out, returns an invalid contract response, or cannot establish a trustworthy current decision, **when** the preview is requested, **then** Trading returns `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE` with `retryable=true` and does not continue to preview or submit an order.
2. **Given** a preview receives a retryable dependency failure, **when** the client retries the read-only preview, **then** the retry remains safe and no automatic order mutation or Portfolio reservation is replayed.

### User Story 4 - Receive clear boundary-aware client feedback (Priority: P2)

As an investor using order entry, I want loading, validation, authorization, rejection, unavailable, and success states to be understandable and accessible, so that I know what action is available to me.

**Why this priority**: The frontend must expose server decisions consistently while keeping eligibility rules and sensitive state on the server.

**Independent Test**: Drive the Gateway preview flow through success, validation, unauthorized, account-rejected, stock-rejected, and dependency-unavailable responses and verify rendered states, focus behavior, retry affordances, and accessible announcements.

**Acceptance Scenarios**:

1. **Given** the preview request is pending, **when** the user waits for the result, **then** the interface shows a non-confusing loading state and prevents duplicate preview actions without implying order submission.
2. **Given** the server returns a safe business rejection, **when** the response is rendered, **then** the interface shows actionable, non-sensitive guidance and does not reproduce account, KYC, provider, or internal error details.
3. **Given** the server returns retryable `503`, **when** the response is rendered, **then** the interface shows an accessible retry action, preserves or displays the correlation identifier as permitted by the shared UX contract, and never automatically submits an order.

## Scope and Boundaries

### In scope

- The server-side eligibility gate for `POST /api/v1/trading/orders/preview`.
- Reuse of the same eligibility policy by the later OR-002 submit flow, without implementing OR-002.
- Gateway-only browser access, authenticated Trading boundary validation, and correlation propagation.
- Current Identity account, role, KYC, and trading-eligibility validation.
- Current Market Data canonical `stockId`, existence, active, supported, and tradable validation.
- Safe business rejection and dependency-unavailable error mapping.
- Frontend order-preview states required to communicate these outcomes.
- Contract-faithful mocks and fixtures for approved dependency states and failures.
- Unit, integration, contract, security, accessibility, end-to-end, and no-side-effect evidence.

### Out of scope

- A separate public eligibility endpoint.
- Implementing Identity account/KYC decisions or Market Data stock administration.
- Funds, holdings, charges, quantities, limit-price rules, market-session rules, or execution.
- Creating, persisting, submitting, filling, cancelling, or reconciling an order.
- Calling Portfolio, locking funds or shares, creating an outbox event, or writing a durable eligibility cache.
- Database migrations, new tables, indexes, or production seed data.
- Browser-direct access to Trading or duplication of server-side eligibility rules in the frontend.
- Full order-form capture beyond the existing OR-001 request shape.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The platform MUST expose this behavior through the approved `POST /api/v1/trading/orders/preview` Gateway route and MUST NOT add a separate public eligibility route.
- **FR-002**: The Gateway MUST authenticate the request, create an `X-Correlation-Id` when absent, and forward the authenticated request and correlation context to Trading.
- **FR-003**: Trading MUST independently validate the trusted authenticated context at its boundary and MUST derive the current `userId` and role from verified security information.
- **FR-004**: Trading MUST ignore or reject client-supplied owner identifiers, account status, KYC status, trading eligibility, or equivalent authority fields.
- **FR-005**: Trading MUST obtain the current subject eligibility through the approved Identity internal route `GET /internal/v1/identity/users/{userId}/eligibility`. The route is internal service-to-service traffic and is not browser- or Gateway-accessible.
- **FR-006**: An account MUST pass Identity validation only when the subject is an investor permitted to trade, the account is `ACTIVE`, KYC is `APPROVED`, and `tradingEligible` is `true`.
- **FR-007**: Trading MUST evaluate Identity eligibility before Market Data eligibility whenever the Identity result is already a rejection, so an ineligible subject is rejected without unnecessary stock-data disclosure.
- **FR-008**: Trading MUST validate the canonical `stockId` through the approved Market Data internal route `GET /internal/v1/market/stocks/{stockId}/eligibility` and MUST NOT use a browser-supplied symbol as a substitute for stock identity.
- **FR-009**: A stock MUST pass Market Data validation only when `exists`, `active`, `supported`, and `tradable` are boolean `true` and `freshness` is `LIVE` or `DELAYED`; `STALE` or `UNAVAILABLE` is untrusted and fails closed.
- **FR-010**: When both eligibility checks pass, Trading MUST pass the authoritative eligibility result into the approved OR-001 preview policy and return the approved preview response contract. TR-US-001 MUST NOT redefine OR-001 calculations or introduce an alternative preview schema; if the OR-001 policy is not yet implemented, contract-faithful test doubles MAY be used until that dependency is available.
- **FR-011**: A successful preview MUST be described and treated as a side-effect-free indicative result; it MUST NOT imply order persistence, submission, execution, or Portfolio reservation.
- **FR-012**: Account rejection MUST return the approved safe `403 TRADING_ACCOUNT_INELIGIBLE` business result with an allow-listed reason code where the contract permits one.
- **FR-013**: Stock rejection MUST return the approved safe `403 STOCK_NOT_TRADABLE` result for inactive, unsupported, or non-tradable stocks, and the approved non-disclosing `404 STOCK_NOT_FOUND` result when the Market Data contract requires not-found behavior.
- **FR-014**: Missing or malformed request data, including an absent or invalid `stockId`, unsupported fields, or invalid OR-001 request shape, MUST return `400 VALIDATION_ERROR` with safe field errors and `retryable=false`.
- **FR-015**: Missing, expired, malformed, invalid, or forged authentication MUST return `401 UNAUTHORIZED` without disclosing account, KYC, or stock existence.
- **FR-016**: An approved contract/state conflict that prevents evaluation MUST return `409 ELIGIBILITY_STATE_CONFLICT` only when the owning Identity or Market Data contract explicitly defines that conflict. If no approved contract defines the condition, Trading MUST NOT invent or emit this error code for TR-US-001. Any contract-defined conflict MUST create no side effect.
- **FR-017**: Identity or Market Data unavailability, timeout, malformed response, invalid contract response, stale response, contradictory fields, or otherwise untrustworthy decision MUST fail closed with `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE` and `retryable=true`.
- **FR-018**: Unexpected failures MUST be mapped to the approved safe `500 INTERNAL_ERROR` behavior and MUST NOT expose stack traces, provider payloads, database details, credentials, or implementation details.
- **FR-019**: Trading MUST preserve the original correlation identifier across dependency calls and responses; generated identifiers MUST remain usable for support and diagnostics.
- **FR-020**: Rejected or unavailable eligibility checks MUST create no Trading order, reservation, outbox event, Portfolio call, or durable eligibility-cache entry.
- **FR-021**: The eligibility guard MUST be reusable by OR-001 preview and the later OR-002 submit operation while keeping submission idempotency and mutation handling outside this story.
- **FR-022**: Dependency retries, if configured, MUST be bounded and safe for read-only eligibility checks; the platform MUST NOT automatically replay a later order mutation because a preview was retried.
- **FR-023**: The frontend MUST render loading, success, validation, unauthorized, account-ineligible, stock-not-tradable, not-found, unavailable, and unexpected-failure states from server responses rather than reimplementing eligibility rules.
- **FR-024**: Retryable unavailable states MUST provide an explicit accessible retry action; retry actions MUST repeat only the read-only preview and MUST never submit an order automatically.
- **FR-025**: All logs, diagnostics, fixtures, and error details MUST exclude access tokens, refresh credentials, KYC documents or values, full account details, provider payloads, database details, and another investor's data.
- **FR-026**: The feature MUST use contract-faithful test fixtures for eligible and ineligible Identity subjects and active, inactive, unsupported, non-tradable, and missing Market Data stocks without adding production seed data.
- **FR-027**: The implementation MUST preserve compatibility with the approved OR-001 request/response contract, shared error envelope, Identity eligibility DTO, Market Data stock/tradability contract, Gateway routing, and correlation behavior.

### API Behavior Contract

#### Request

The request remains the approved OR-001 shape:

```json
{
  "stockId": "uuid",
  "side": "BUY",
  "orderType": "MARKET",
  "quantity": 50,
  "limitPrice": null
}
```

`stockId` is required and canonical. Ownership and eligibility fields are server-owned and are not accepted as authoritative request inputs. Unknown fields follow the shared DTO contract and are rejected.

#### Success

When eligibility passes, the endpoint returns the existing OR-001 preview response. The response may contain indicative price, estimated amount, charges, balance, market-session, warnings, and quote-time fields only as already approved by OR-001. TR-US-001 does not define or change those calculations.

#### Error behavior

| Condition | Status | Code | Retryable |
|---|---:|---|---:|
| Invalid request or unknown field | 400 | `VALIDATION_ERROR` | false |
| Missing or invalid authentication | 401 | `UNAUTHORIZED` | false |
| Account is not eligible | 403 | `TRADING_ACCOUNT_INELIGIBLE` | false |
| Stock is inactive, unsupported, or not tradable | 403 | `STOCK_NOT_TRADABLE` | false |
| Stock cannot be resolved under the approved non-disclosing contract | 404 | `STOCK_NOT_FOUND` | false |
| Approved evaluation/state conflict | 409 | `ELIGIBILITY_STATE_CONFLICT` | false |
| Dependency unavailable, timeout, malformed, stale, contradictory, or untrustworthy | 503 | `ELIGIBILITY_DEPENDENCY_UNAVAILABLE` | true |
| Unexpected safely unmapped failure | 500 | `INTERNAL_ERROR` | false unless the shared policy says otherwise |

Every error uses the shared safe envelope and retains the correlation ID. Messages are user-actionable and must not disclose sensitive or provider-internal information.

## Edge Cases

- A request omits `stockId`, supplies a malformed identifier, or includes an unsupported field: return `400 VALIDATION_ERROR` and do not call either dependency.
- A request contains a valid stock but the authenticated subject is not an investor or has any non-eligible Identity state: reject from the account decision and do not disclose stock resolution details.
- Identity returns a response with missing, null, contradictory, stale, or schema-incompatible eligibility fields: treat the decision as untrustworthy and return retryable `503`.
- Market Data returns a missing, inactive, unsupported, or non-tradable stock: return the contract-required safe business result without persisting order state.
- Gateway proof, bearer authentication, or trusted subject context is missing or invalid: return `401` or the approved boundary rejection without revealing account or stock existence.
- A dependency recovers after a timeout: a later read-only retry may proceed, but no prior uncertain attempt may be interpreted as order approval or replayed as a mutation.
- A client submits owner, account, KYC, role, or eligibility fields in addition to the approved request: reject unknown fields or ignore them as non-authoritative according to the shared DTO contract.
- Any unexpected exception occurs after dependency checks: map it to the safe internal-error contract and retain correlation evidence without exposing internal details.

### Key Entities

- **Authenticated subject context**: The verified identity and role used to determine which investor is requesting the preview; it is derived from trusted security context, not request body data.
- **Identity eligibility decision**: The current account status, role permission, KYC status, trading eligibility, and safe reason information returned by Identity.
- **Stock eligibility decision**: The current canonical stock identity and active, supported, and tradable state returned by Market Data.
- **Preview request and result**: The existing OR-001 request and side-effect-free preview response. This feature adds a gate but does not introduce a new durable entity.
- **Eligibility error**: A safe, correlation-aware business or dependency outcome with status, stable code, message, optional field errors/reason code, and retryability.

No new persistent entity, table, index, migration, production seed, or durable cache is required.

## Security, Privacy, and Boundary Requirements

- The API Gateway is the only public HTTP entry point. Direct browser-to-Trading calls are unsupported and must be rejected by the existing service boundary controls.
- Trading must validate the approved authenticated context independently; client identity headers and body fields cannot override verified subject information.
- Identity remains the owner of account status, role, KYC status, and derived trading eligibility. Market Data remains the owner of stock master and tradability state.
- Business rejection must not be used to reveal whether an unrelated account or stock exists. Unauthorized responses must not disclose account or KYC state.
- Logs and audit/diagnostic records may contain only safe decision category, safe identifiers, latency, outcome, and correlation data allowed by the redaction policy.
- No credentials, refresh tokens, KYC contents, provider responses, raw security claims, cross-user data, or database internals may appear in responses, logs, fixtures, or test evidence.
- The feature has no financial mutation; therefore it must not invoke Portfolio reservation, write an order, or emit an order/outbox event.

## Frontend and Experience Requirements

- The existing Gateway order-preview experience remains the single client entry point.
- The client owns presentation state only: loading, validation, success, denied, unavailable, and failure rendering. It does not own account, KYC, role, stock support, or tradability decisions.
- Field-level validation must identify invalid request input and associate errors with the relevant control.
- Unauthorized, account-ineligible, stock-ineligible, and dependency-unavailable states must use calm, actionable, non-sensitive copy and must not imply that an order was placed.
- The `503` state must expose a keyboard-operable retry action and must not automatically replay order submission.
- State changes and server errors must be announced accessibly; focus must move predictably to the relevant error or result region without trapping the user.
- Status meaning must not depend on color alone. Controls require visible focus, semantic labels, and appropriate disabled/pending behavior.
- The experience must remain usable at supported desktop and mobile viewport sizes and follow the approved Trading handoff and shared UX-state contract.
- Correlation information may be shown or copied only according to the shared UX contract; it must remain safe to expose.

## Observability and Operations

- Propagate `X-Correlation-Id` through Gateway, Trading, Identity, and Market Data calls and return it in the response envelope and response header where required by the shared contract.
- Emit structured safe diagnostics for decision category, dependency outcome, duration, retry count, and final result without raw dependency payloads or secrets.
- Provide measurable counters for eligible previews, account rejections, stock rejections, unauthorized requests, validation failures, dependency-unavailable outcomes, and unexpected failures.
- Record dependency latency and timeout/unavailable outcomes sufficiently to support bounded retry and incident diagnosis.
- Preserve existing health/readiness behavior and document dependency-degraded behavior in the implementation quickstart.
- Alerting thresholds and operational dashboards must use approved platform conventions; no new service-level objective is invented by this story.

## Verification and Evidence

| Evidence area | Required coverage | Acceptance criteria |
|---|---|---|
| Unit | Account/KYC/role/trading matrix, stock-state matrix, decision precedence, error mapping, malformed/stale/contradictory responses, client-field authority | FR-003–FR-018, FR-020 |
| Integration | Gateway-to-Trading authenticated preview, Identity and Market Data contract-faithful doubles, ordering, timeout/unavailable paths, no Portfolio call or persistence | FR-001–FR-022 |
| Contract | OR-001 request/response, shared error envelope, Identity DTO/status values, Market Data stock/tradability response, correlation propagation, Gateway-only routing | FR-001, FR-002, FR-005, FR-008, FR-010, FR-013–FR-019, FR-027 |
| Security | Missing/expired/forged token, non-investor role, cross-user fields, direct-service access, non-disclosure, sensitive-log redaction | FR-003, FR-004, FR-015, FR-025 |
| Frontend/accessibility | All UX states, actionable messages, retry affordance, focus/keyboard behavior, semantic errors, non-color cues, responsive order-preview behavior | FR-023–FR-024 |
| End to end | Eligible preview, account-denied, stock-denied, unavailable dependency, correlation visibility, proof of no order/reservation side effect | FR-001, FR-010–FR-024 |
| Regression | Existing Trading scaffold security, correlation, error, health, and order-preview tests continue to pass | FR-001, FR-027 |

## Assumptions

- The approved v1 baseline requires `ACTIVE` account status, investor permission, `APPROVED` KYC, and `tradingEligible=true` for Trading order flows.
- Identity and Market Data contracts provide current decisions or an approved trusted internal equivalent; Trading does not read their databases directly.
- The OR-001 preview contract defines the remaining order fields and preview calculations. TR-US-001 owns the eligibility gate and preview orchestration boundary only; it does not redefine OR-001 rules. If the OR-001 policy is unavailable during isolated development, contract-faithful test doubles are used and no alternative production schema is invented.
- A missing, stale, contradictory, null, or schema-incompatible dependency response is not safely interpretable as business ineligibility and therefore is treated as unavailable.
- Contract-faithful local mocks are acceptable in Sprint 1 when they expose the full approved success, rejection, timeout, unavailable, and malformed-response matrix.
- Dependency connect/read timeouts remain deployment configuration; the approved retry budget is at most one retry for retryable read transport failures, with no retry for business rejection, malformed contracts, or mutations.
- The frontend uses existing shared UX, accessibility, responsive, authentication, and error-envelope conventions.
- No database change is needed because this story is a read-only eligibility gate and the existing Trading scaffold has no approved order persistence requirement for this story.

## Dependencies

- TR-SPEC-001 and the approved Trading OR-001 order-preview contract.
- PLAT-006 Gateway authentication, routing, correlation, DTO validation, and common error behavior.
- ID-US-001 and the approved Identity current-user/eligibility contract.
- MD-US-001 and the approved Market Data stock-master/tradability contract.
- Internal service-authentication, audit/redaction, observability, and security policies.
- Existing Trading service scaffold, security filters, correlation handling, error handling, configuration, and test conventions.
- Identity and Market Data approval is recorded for the internal eligibility-read routes, response fields, value semantics, error mappings, freshness rules, authentication, correlation, timeout, and retry behavior. Production dependency calls remain subject to implementation verification.

## Risks and Clarifications

- **Risk**: A dependency can return a syntactically valid but semantically contradictory result. **Mitigation**: validate the contract and fail closed as retryable unavailability.
- **Risk**: Client state can become stale between preview and submit. **Mitigation**: keep the guard reusable and require authoritative validation again in the later submit flow.
- **Risk**: A direct service route could bypass Gateway policy. **Mitigation**: retain service-side Gateway proof validation and direct-access security tests.
- **Decision**: No `[NEEDS CLARIFICATION]` marker is required; the story and approved contracts define the route, decision order, statuses, side-effect boundary, and response behavior sufficiently for planning.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of preview requests reaching Trading are evaluated against verified subject context; no client-supplied ownership or eligibility field is used as an authority source.
- **SC-002**: 100% of eligible preview requests validate both current Identity eligibility and current Market Data stock eligibility before the OR-001 preview result is returned.
- **SC-003**: 100% of account, stock, validation, authentication, conflict, and dependency outcomes use the approved status/code/retryability mapping and preserve a correlation identifier.
- **SC-004**: 100% of rejected or unavailable eligibility checks create zero order, reservation, Portfolio, outbox, or durable eligibility-cache side effects.
- **SC-005**: In contract and integration tests, every defined account-state, stock-state, malformed-response, timeout, and unavailable dependency scenario produces the expected safe outcome without sensitive data in the response or captured logs.
- **SC-006**: In accessibility and end-to-end checks, users can identify the current preview state and the next permitted action using keyboard operation and non-color status cues, including an explicit retry action for retryable unavailability.
- **SC-007**: A successful preview is distinguishable from order submission in all tested response, frontend, and user-facing copy paths; no preview retry automatically submits an order.

## Traceability Sources

- `docs/userstories/trading-service/TR-US-001.md`
- `contracts/services/trading-service.md`
- `contracts/services/api-gateway.md`
- `contracts/services/identity-service.md`
- `contracts/services/market-data-service.md`
- `contracts/services/frontend.md`
- `contracts/platform/internal-service-auth-v1.md`
- `contracts/platform/audit-redaction-policy-v1.md`
- `contracts/project-level-contracts.md`
- `contracts/consolidated-api-contracts-v1.md`
- `docs/requirements/PROJECT-REQUIREMENTS.md`
- `docs/architecture/service-dependency-map.md`
- `docs/backend/backend-guidance.md`
- `docs/frontend/handoffs/trading.md`
- `docs/frontend/handoffs/acceptance-matrix.md`
- `specs/001-frontend-integration-contract/contracts/ux-state-contract.md`
- `specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md`
- `docs/userstories/identity-service/ID-US-001.md`
- `docs/userstories/market-data/MD-US-001.md`
- `services/trading-service/README.md` and current Trading source, tests, configuration, and migrations
- `specs/002-pf-us-001-create-portfolio-account-wallet/plan.md` as required repository context

## Next Spec Kit Artifacts

The next workflow phases must use this specification to produce the implementation package for exactly TR-US-001:

- `plan.md`: implementation approach, Constitution Check, source structure, ownership, dependencies, security, observability, testing, and rollback.
- `research.md`: resolved repository and contract decisions, including any implementation gaps.
- `data-model.md`: explicitly document that no persistent data model or migration is required and identify request/decision representations if needed.
- `contracts/`: document only approved Trading/Identity/Market Data/Gateway compatibility changes or confirm that existing contracts remain authoritative.
- `quickstart.md`: local mock/dependency setup, preview scenarios, health checks, and verification commands.
- `tasks.md`: dependency-ordered, independently checkable implementation and verification tasks.

No implementation, migration, contract mutation, or task execution is authorized by this specification phase.
