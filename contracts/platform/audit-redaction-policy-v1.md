# Shared Audit Redaction Policy v1

Status: Draft for PLAT-011 implementation alignment
Version: `audit-redaction-policy-v1`
Applies to: audit events, structured logs, fixtures, diagnostics, and exports

## Non-negotiable prohibitions

Never store or log passwords, access tokens, refresh tokens, OTP values, API keys,
secrets, raw PAN or Aadhaar values, KYC document contents, full bank-account numbers,
private financial payloads, unsafe provider payloads, stack traces, or internal
database details. This applies to `beforeData`, `afterData`, `metadata`, reason codes,
error messages, logs, and exports.

## Allowlists

`beforeData` and `afterData` are optional objects limited to safe state labels:
`status`, `state`, `lifecycleState`, `eligibility`, `deliveryStatus`,
`settlementState`, and `reasonCode`. Values are bounded strings from the owning
service's approved state vocabulary. They are not copies of requests, responses,
entities, or provider payloads.

`metadata` is required but may be empty. Its only keys are `source`, `operation`,
`transport`, `eventType`, `providerStatus`, `jobName`, `retryCount`, `attempt`,
`batchSize`, `dryRun`, and `redactionApplied`. Values are safe bounded strings,
bounded integers, or booleans. Sensitive IDs and payloads are not metadata.

The JSON Schema enforces these key sets with `additionalProperties: false`. A service
may narrow an allowlist in its own contract but may not widen it without a reviewed
shared-contract change.

## Masking and omission

1. Prefer omission. If a field is not explicitly allowlisted, do not record it.
2. Do not attempt to make a secret safe by hashing, encrypting, truncating, or placing
   it in a reason string; omit it and record only a safe classification such as
   `VALIDATION_FAILED`.
3. A non-secret identifier may use an approved partial mask such as `****1234` only
   when the owning service has approved that display need. Full account numbers and
   government identifiers remain prohibited.
4. Record safe provider status or a provider error classification, never the raw
   provider response, request, headers, credentials, or stack trace.
5. Record safe operational facts such as retry count or transport, never SQL,
   connection strings, hostnames, schema names, file paths, or infrastructure dumps.
6. Redaction occurs before serialization, persistence, structured logging, and export.
   `redactionApplied=true` may be included in metadata when any input was removed.

## Review and incident handling

Every producer validates against the shared schema and allowlists before writing.
Fixtures and export tests must assert that prohibited terms and representative
sensitive values are absent. If unsafe data is detected, stop the write/export,
emit only a safe failure classification, and follow the private security reporting
process. Do not repair history by mutating an append-only audit record.

Exact authorization roles, retention duration, archive medium, export format, and
legal-hold/purge policy are unresolved repository decisions and must be approved by
the owning service and security/privacy reviewers before implementation.
