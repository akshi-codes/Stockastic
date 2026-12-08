# PLAT-009 contract fixtures

These fixtures are non-sensitive, shared test inputs for the PLAT-009 internal
communication contract. They are not a production DTO library and do not create
a broker, endpoint, schema, database, or runtime consumer.

## Ownership and scope

- Identity owns service-token issuance and receiver claim validation.
- Market Data owns the approved finalized-candle producer outbox flow and its
  local operational evidence.
- Portfolio owns reservation ingress/state and the valuation response consumer
  boundary; Trading owns reservation orchestration.
- The deterministic consumer in `frontend/tests/contract/plat009DeliveryHarness.test.js`
  is shared contract-test infrastructure only. It produces one observable test
  effect and is not a production consumer.
- Notification and Market AI are future-cycle services and are excluded.
- No fixture may contain credentials, service tokens, authorization material,
  restricted payloads, new routes, new event names, shared tables, or cross-schema
  writes.

## Fixture map

| Fixture | Purpose |
|---|---|
| `service-token-claims.json` | Valid and invalid non-sensitive token claim cases |
| `internal-boundary-cases.json` | Header, deadline, version, idempotency, error, and unknown-field cases |
| `delivery-envelope-v1.json` | Approved ingress, envelope, acknowledgement, destination, and policy contract |
| `delivery-scenarios.json` | Deterministic delivery, duplicate, replay, and mismatch scenarios |
| `compatibility-scenarios.json` | Additive and breaking compatibility cases |

## Executable verification

Run the test-only consumer harness from `frontend`:

```powershell
npm test -- --run tests/contract/plat009DeliveryHarness.test.js
```

Run service-local suites with the commands in
`specs/003-plat-009-interservice-contracts/quickstart.md`. PostgreSQL/Compose
integration evidence is only required when the local service suite enables it;
the repository's Compose file currently supplies PostgreSQL only.

Evidence must retain safe status, attempt, retry, failure classification,
correlation ID, and schema version. It must never retain tokens, credentials,
authorization headers, secrets, or restricted payload fields.
