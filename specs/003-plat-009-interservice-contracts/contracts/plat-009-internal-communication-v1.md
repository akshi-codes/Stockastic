# PLAT-009 Internal Communication Contract v1

This feature-local contract records the approved wire and boundary decisions for implementation. Existing service contracts remain authoritative for domain fields and business rules.

## Boundary and authentication

- Internal service calls use approved `/internal/v1/**` routes.
- Every call carries `X-Internal-Service-Token`; the receiver validates the token independently.
- Identity issues the existing short-lived service-token shape through `POST /internal/v1/identity/token` using configured runtime-injected Basic credentials. The token endpoint is not Gateway-visible.
- Receiver validation includes signature, issuer, audience, time claims, `token_type=service`, `service_name`, `sub`, `scope=internal`, explicit caller allowlist, and operation permission.
- User tokens, Gateway proof headers, caller-supplied identity headers, and browser credentials do not substitute for a service token.
- Service Registry supplies discovery metadata only. It does not authenticate a call or own business data.

## Common headers

| Header | Requirement |
|---|---|
| `X-Internal-Service-Token` | Required on every internal call; never logged |
| `X-Correlation-Id` | Required or generated at the boundary, then propagated unchanged |
| `X-Deadline-At` | Absolute UTC timestamp; propagated unchanged; expired work is rejected/stopped |
| `Contract-Version` | Required and supported value is `1` for this feature |
| `X-Idempotency-Key` | Required for approved mutations; omitted for the read-only valuation call |

Unknown fields and server-owned identity values are rejected. Response DTOs must preserve the owning service's authoritative outcome.

## Approved Market Data valuation REST contract

Caller: `portfolio-service` only. Receiver: Market Data. Read-only. Not exposed through the Gateway.

```text
POST /internal/v1/market/valuations
```

Request DTO: `MarketValuationRequestV1`

```json
{
  "stockIds": ["uuid"]
}
```

Response DTO: `MarketValuationResponseV1`

```json
{
  "valuations": [
    {
      "stockId": "uuid",
      "currency": "INR",
      "price": 123.45,
      "valuationTimestampUtc": "2026-09-16T10:15:30Z",
      "freshness": "LIVE",
      "reason": null
    }
  ]
}
```

`price` is nullable. `freshness` uses the approved `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE` values. `reason` is non-sensitive. Portfolio must not read Market Data PostgreSQL or Redis directly and does not consume a tick-level stream for v1.

## Approved Trading-to-Portfolio reservation surfaces

These routes are the approved communication surfaces; request and response business fields remain owned by Portfolio/Trading contracts and must not be invented by PLAT-009.

- `POST /internal/v1/portfolio/reservations/cash`
- `POST /internal/v1/portfolio/reservations/holdings`
- `GET /internal/v1/portfolio/reservations/{reservationId}`
- `POST /internal/v1/portfolio/reservations/{reservationId}/commit`
- `POST /internal/v1/portfolio/reservations/{reservationId}/release`
- `POST /internal/v1/portfolio/reservations/{reservationId}/reconcile`

Mutation calls use operation-scoped idempotency, correlation, unchanged deadline, contract version, and Portfolio-authoritative outcomes. On a timeout or ambiguous response, Trading performs an authoritative lookup or approved reconciliation before another non-idempotent effect. Trading never writes Portfolio data.

## Market Data execution communication

- Trading uses only the approved authenticated execution path where the Market Data contract requires market validation or execution monitoring.
- The approved internal execution event type is `market-data.realtime-price.updated`.
- Browser display events use `market-data.price.updated` and cannot control execution.
- `MARKET_5M_CANDLE_CLOSED` remains a separate finalized-candle event.
- This contract does not invent a new stream route, event name, broker, or persistence table.

## Response and error classification

| Result | Classification | Caller behavior |
|---|---|---|
| `400` malformed/invalid DTO or unsupported request shape | Business/non-transient | Do not automatically retry |
| route `{consumer}` or envelope `destination` does not match the authenticated receiver | Business/non-transient | Reject without a domain effect; do not automatically retry |
| `401` missing/invalid/expired token | Business/non-transient | Refresh/configure credentials through the approved path; do not replay the business effect blindly |
| `403` caller or operation not allowed | Business/non-transient | Do not automatically retry |
| `404` unknown resource or route | Business/non-transient unless the owning contract says otherwise | Do not automatically retry |
| `409` conflict/duplicate/business state conflict | Business/non-transient | Use the owning authoritative lookup/idempotent result |
| `429` bounded throttling | Transient only when the service contract permits | Retry within deadline and bound |
| `500` receiver failure | Transient only when safe and allowed | Retry within deadline and idempotency policy |
| `503` dependency/discovery unavailability | Transient | Retry within deadline and configured bound |
| timeout or lost acknowledgement | Ambiguous | Lookup/reconcile before another non-idempotent effect |

An expired deadline is terminal for the current attempt. A retry must not begin if it would exceed `X-Deadline-At`.

## Durable delivery

1. The producer commits its domain change and producer-owned outbox record atomically in its own schema.
2. A local worker safely claims eligible records, records attempt metadata, and calls the consumer-owned `POST /internal/v1/{consumer}/inbox/events` ingress with `DeliveryEnvelopeV1`.
3. The receiver requires `X-Internal-Service-Token`, `X-Correlation-Id`, and `X-Deadline-At`, verifies that `{consumer}` and envelope `destination` both match its authenticated service identity, and rejects mismatches as non-retryable with no business effect. The ingress is never exposed through the public Gateway or browser.
4. The receiver returns a safe acknowledgement containing `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and delivery status.
5. The consumer authenticates, validates event type, source, destination, schema version, envelope, and payload, and records/claims inbox identity locally. The deterministic test-only consumer harness performs the same checks for shared US2 evidence without becoming a production consumer.
6. Deduplication uses the approved event ID and schema-version identity so duplicate delivery, replay, and lost acknowledgements cannot repeat the business effect.
7. Business errors, invalid/unsupported contracts, authorization failures, and poison payloads are non-transient. Timeouts, dependency outage, discovery failure, and approved `5xx`/`429` conditions may be transient under the bounded policy of at most 5 attempts with backoff of 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes.
8. No retry starts after `X-Deadline-At`. Failed work is inspectable through Market Data's approved producer controls, shared fixture-driven delivery tests, and only an explicitly approved production consumer's controls, with a maximum of 100 records per page. Replay is one event per operator action, capped at 3 replay attempts per event, and is authorized, audited, idempotent, and deduplicated.
9. No broker, shared delivery database, direct database polling, cross-schema write, or unapproved event name is introduced.

Unconditional PLAT-009 delivery-failure, retry-bound, inspection, and replay evidence is limited to Market Data's approved producer outbox flow and the shared deterministic test-only consumer harness. Portfolio and Trading delivery-failure tests, delivery workers, inspection controls, and replay controls remain conditional on a future explicitly approved production-consumer mapping.

Every state-changing delivery, inspection, replay, or reconciliation operation produces an append-only audit record containing actor, action, target, timestamp, outcome, correlation ID, and schema version. Sensitive payloads are excluded or redacted.

## Test-only consumer harness

The shared PLAT-009 contract fixtures provide a deterministic test-only consumer harness. It validates `DeliveryEnvelopeV1`, event type, source, route/destination identity, destination, schema version, and payload; deduplicates by `(eventId, schemaVersion)`; produces one observable test business effect for the first valid delivery; and proves duplicate delivery and approved replay do not produce a second effect. The harness is not a production domain consumer and owns no endpoint, database, schema, broker, or business rule. Notification and Market AI remain excluded.

## Delivery-worker operations

Each applicable delivery worker must expose liveness and readiness health checks and safe metrics for pending, claimed, retrying, failed, and exhausted delivery, claim age, retry count, and failure counters. Diagnostics may retain correlation IDs and safe classifications but must never contain service tokens, authorization material, secrets, or restricted payloads. Health/readiness/metrics verification is part of release evidence.

## Approved flow ownership

- Trading → Portfolio: Portfolio owns reservation ingress and reservation state; use the approved authenticated internal REST surfaces.
- Portfolio → Market Data: Market Data owns `POST /internal/v1/market/valuations` and its valuation DTOs.
- Market Data → Trading: use the approved authenticated execution WebSocket for `market-data.realtime-price.updated`; do not route realtime tick delivery through the outbox.
- Finalized Market Data candles: Market Data owns the producer outbox for `MARKET_5M_CANDLE_CLOSED`; implement a consumer only after an approved consumer is explicitly defined.
- Notification and Market AI are excluded from PLAT-009.

## Compatibility and redaction

- Additive optional response fields may be introduced within version `1` only when compatibility fixtures pass.
- Incompatible changes require a new route or schema version, migration notes, dependent tests, and owner approval.
- Logs, errors, metrics, audit records, fixtures, and replay output redact service tokens, Basic credentials, authorization material, secrets, and restricted domain payloads.
- Correlation IDs and safe error codes may be retained for diagnosis; raw credentials and sensitive payloads may not.

## Gateway and frontend boundary

- The frontend consumes only approved Gateway-visible `/api/v1/**` outcomes where needed.
- The frontend, browser, and public Gateway paths cannot invoke `/internal/v1/**`, inspect delivery records, or access service databases.
- Gateway/platform integration supplies boundary evidence and routing exclusion; it does not become the owner of service business data.

## Implementation boundary note

The implementation supplies only the approved Market Data valuation transport,
Portfolio valuation client, Trading reservation transport client, execution-event
DTO, shared fixture harness, and opt-in Market Data producer-worker operations.
Reservation business request/response fields remain unspecified by the existing
Portfolio and Trading contracts; PLAT-009 does not invent them. The finalized
candle consumer, Portfolio/Trading inbox workers, inspection controls, and replay
controls remain conditional on an explicit production-consumer approval.

The current Portfolio and Trading service contracts also leave the reservation
business DTO fields, and the Market Data/Trading contracts leave the execution
WebSocket route and handshake, unspecified. Those are **NEEDS CLARIFICATION**
owner-story inputs; this feature does not invent them.
