# Stockastic Project-Level Contracts

Status: Approved  
Generated: 2026-08-31  
Scope: all Stockastic deployables and cross-service integration surfaces

## 1. Deployment and Ownership Contract

The release contains exactly these deployable applications unless an approved architecture update changes the set: `frontend`, `api-gateway`, `service-registry`, `identity-service`, `market-data-service`, `trading-service`, `portfolio-service`, `notification-service`, and `market-ai-service`.

| Deployable | Owns Business Records | Contract Responsibility |
| --- | --- | --- |
| Frontend | No | Browser routes, state ownership boundaries, UI states, accessibility, API consumption |
| API Gateway | No | Public entry, routing, CORS, correlation forwarding, gateway-safe error behavior |
| Service Registry | No | Eureka registration/discovery metadata and health visibility |
| Identity Service | Yes, `identity` schema | Users, sessions, roles, account state, profile, KYC, admin KYC decisions |
| Market Data Service | Yes, `market_data` schema | Stock master, quotes, history, indicators, scanner, market streams |
| Trading Service | Yes, `trading` schema | Orders, watchlists, alerts, auto-sell rules, SIP plans, execution state |
| Portfolio Service | Yes, `portfolio` schema | Wallet, banks, OTP challenges, reservations, holdings, ledger, settlements, portfolio reports |
| Notification Service | Yes, `notification_delivery` schema | Notification inbox, delivery state, ticketed notification sockets |
| Market AI Service | No write-owned business schema | Read-only assistant orchestration and approved context retrieval |

## 2. Boundary Contract

| Boundary | Rule |
| --- | --- |
| Public HTTP | Browser REST traffic enters only through `/api/v1` on API Gateway. Browsers never call `/internal/v1`. |
| Internal HTTP | Service-to-service REST uses `/internal/v1`, authenticated service identity, correlation IDs, and versioned DTOs. |
| WebSockets and live price delivery | The public browser price stream is display-only and uses `market-data.price.updated`; it cannot trigger mutations or control Trading monitoring. Trading receives the separate authenticated `market-data.realtime-price.updated` execution stream for active stop-loss/auto-sell rules. Notification owns user notification streams. Mutations use REST commands. |
| Data | Each service writes only its owned schema. Cross-service workflows use APIs, scalar identifiers, producer-owned outboxes, or explicitly approved read-only queries. |
| Layering | Persistence-backed service requests follow `Controller -> Service -> Repository`. Services own validation, authorization requiring loaded data, orchestration, transactions, and state transitions. |
| DTOs | API DTOs, event payloads, and JPA entities are distinct. JPA entities are never exposed through responses. |

## 3. Common REST Contract

| Concern | Rule |
| --- | --- |
| Base path | Public routes use `/api/v1/{service-area}/...`; internal routes use `/internal/v1/{service-area}/...`. |
| JSON style | `camelCase` fields. Unknown fields are rejected for commands unless an owning service explicitly documents tolerant parsing. |
| IDs | Public identifiers are opaque strings. Clients must not infer database key semantics. |
| Time | UTC ISO-8601. Timestamp fields should end with `AtUtc` or `TimestampUtc`. |
| Money and quantity | Decimal-safe JSON numbers with explicit currency where monetary value is exposed. No formatted currency strings. |
| Pagination | Identity/Admin/Market/Portfolio use `page` and `pageSize`; Trading lists use `cursor` and `limit`. Results must be bounded. |
| Correlation | Gateway accepts or creates `X-Correlation-Id`. Every downstream request, log, outbox record, and error includes it. |
| Auth subject | User ID, role, account status, and reviewer identity are derived from authentication, not request bodies. |
| Sensitive data | Responses and logs never contain passwords, refresh tokens, OTP values, full PAN/Aadhaar, biometrics, KYC documents, secrets, or full bank account numbers. |

### Error Envelope

All public APIs and service-owned internal APIs return the same safe error shape unless the caller is a standards-defined infrastructure endpoint such as Eureka or Actuator.

```json
{
  "code": "VALIDATION_ERROR",
  "message": "One or more fields are invalid.",
  "correlationId": "corr-8c9f2d",
  "fieldErrors": [
    { "field": "quantity", "code": "MUST_BE_POSITIVE", "message": "Quantity must be greater than zero." }
  ],
  "retryable": false
}
```

Standard statuses: `400` validation, `401` authentication, `403` ownership/eligibility, `404` non-disclosing not found, `409` state/idempotency conflict, `429` rate limited, `500` internal error, and `503` dependency unavailable.

## 4. Security and Authorization Contract

1. Public unauthenticated endpoints are explicitly listed in service contracts; all other public endpoints require an access token.
2. Refresh credentials are protected from client-side script access and are never returned in JSON.
3. Services validate authentication or internal service identity at their own boundary; Gateway routing is not sufficient authorization.
4. Server-side authorization remains effective when frontend controls are hidden or bypassed.
5. Account, KYC, ownership, lifecycle, and resource-state checks that require loaded data are enforced in service layer code.
6. Admin/reviewer operations record actor, action, target, timestamp, outcome, reason where applicable, and correlation ID.

## 5. Idempotency Contract

`Idempotency-Key` must be a UUID and is mandatory for these command families:

| Command Family | Scope | Duplicate Behavior |
| --- | --- | --- |
| Order submit and cancellation | User, operation type, order or request payload hash | Return prior result; never create a second order or second cancellation side effect |
| Portfolio reserve, commit, release, reconcile | Operation type, order ID, reservation ID, correlation chain | Return prior result; never double lock, double release, double debit, or double credit |
| Funding and withdrawal | User, wallet, funding/withdrawal request, action token where applicable | Return prior result; never duplicate ledger entries |
| SIP create and status change | User, stock, SIP ID or creation payload | Return prior result or `409 IDEMPOTENCY_CONFLICT` for mismatched replay |
| Automation and alert execution | Rule ID, trigger observation, target order ID where applicable | Execute at most once for the same trigger |
| Notification ingestion | Producer event ID and schema version | Store or update once; never duplicate user-visible notifications |

## 6. Cross-Service Workflow Contract

| Workflow | Required Sequence |
| --- | --- |
| Investor order | Market/Portfolio reads -> Trading preview -> explicit user confirmation -> Trading submit with idempotency key -> Portfolio reserve -> Trading execution/cancel/reject -> Portfolio commit/release/reconcile -> notification or polling refresh |
| KYC approval | Identity loads submission -> reviewer decision from pending state -> Identity audit and state transition atomically -> notification event emitted through outbox |
| Price alert | Market price update -> Trading evaluates active alert once -> Trading deactivates triggered alert -> notification event emitted |
| Auto-sell | Market price update -> Trading validates rule and available holding -> Trading submits through normal sell path -> Portfolio reserve/commit/release rules apply -> rule deactivates on one-time success |
| SIP execution | Scheduler picks due plan -> Trading submits through normal buy path with operation idempotency -> Portfolio reserve/commit/release rules apply -> execution attempt recorded |
| Reporting | Owning services expose authorized projections. Frontend composes client-side reports through Gateway. No service writes another service's reporting tables. |

## 7. Event Envelope Contract

Producer-owned outbox events use the following envelope unless a service contract tightens it.

```json
{
  "eventId": "uuid",
  "eventType": "trading.order.executed",
  "source": "trading-service",
  "destination": "notification-service",
  "aggregateType": "ORDER",
  "aggregateId": "orderId",
  "schemaVersion": "1.0.0",
  "occurredAtUtc": "2026-08-31T10:15:30Z",
  "correlationId": "corr-8c9f2d",
  "status": "PENDING_DELIVERY",
  "retryCount": 0,
  "lastError": null,
  "payload": {}
}
```

Event names use `<source>.<aggregate>.<past-tense-event>`. Consumers are idempotent by `eventId` and `schemaVersion`.

## 8. WebSocket Contract

| Channel | Owner | Auth | Allowed Payloads | Forbidden Payloads |
| --- | --- | --- | --- | --- |
| `/api/v1/market/stream` | Market Data | Market policy; public or token-bound as owner approves | Quote, OHLCV, freshness, sequence, provider/receipt timestamps | Commands, order requests, wallet changes |
| `/api/v1/notifications/ws?ticket=...` | Notification | Short-lived single-use ticket from authenticated REST call | User-owned notification status and unread-count messages | KYC documents, tokens, OTP values, full bank/PAN/Aadhaar, mutation commands |

Clients reconnect with bounded backoff, avoid duplicate subscriptions, release unused subscriptions, and fall back to polling or refresh-based data.

## 9. Compatibility and Deprecation Contract

1. Additive nullable response fields are non-breaking when documented.
2. Removing fields, changing meanings, narrowing enum values, changing idempotency behavior, or moving ownership is breaking.
3. Breaking changes require a new route or schema version, migration plan, dependent test updates, and owner approval.
4. Internal contracts follow the same compatibility rules as public contracts because service teams are independent.

## 10. Required Verification

Every service must provide:

| Verification Type | Required Coverage |
| --- | --- |
| Unit tests | Service-layer validation, calculations, state transitions, idempotency decisions |
| Controller tests | Request validation, auth/authorization boundaries, response DTOs, error envelope |
| Repository/integration tests | Migrations, transactions, ownership filters, bounded queries |
| Security tests | Cross-user access denial, role restrictions, sensitive-data redaction |
| Contract tests | Public/internal REST shapes, WebSocket message shapes, event envelopes where applicable |
| Smoke tests | Health, discovery/routing, critical happy path, critical failure path |

## 11. Release Gate

A story may move to ready-for-dev only when its owning service contract names the endpoint/event/message, request and response DTOs, auth model, validation rules, errors, idempotency behavior if applicable, persistence owner, dependent contracts, and test expectations.
