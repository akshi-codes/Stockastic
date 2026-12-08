# Shared Audit Event Contract v1

Status: Draft for PLAT-011 implementation alignment
Version: `audit-event-v1` / `schemaVersion: 1`
Scope: Shared contract only; service implementations and migrations are out of scope.

## Story and traceability

This contract supports **PLAT-011 — Implement the uniform audit-event envelope and
service-local audit migrations**.

| Field | Value |
| --- | --- |
| Sprint / status | Sprint 1 / To Do |
| Owners | All backend owners |
| Owning service | All domain services |
| Priority / estimate | Medium / 5 points |
| Dependencies | PLAT-005 and PLAT-006 |
| Traceability | PRD 1.1, 11, 13, 17 |

## Purpose and boundary

An audit event records a security-sensitive, administrative, lifecycle, financial,
or other approved state transition in a uniform, append-only shape. It is a logical
contract; it is not a shared database, repository, transport, or audit microservice.

The contract does not contain business entities, service repositories, database
access, service migrations, cross-schema writes, or centralized audit storage.

## Envelope

JSON uses camelCase. Required fields are marked **required**; all other fields are
optional. `null` is not a substitute for omitting an unavailable optional value.

| JSON field | Required | JSON type | PostgreSQL baseline | v1 validation limit / rule |
| --- | --- | --- | --- | --- |
| `auditId` | Yes | string | `uuid` PK | RFC 4122 UUID; generated once per record |
| `serviceName` | Yes | string | `varchar` | 100 characters; registered service name, not a hostname or secret |
| `schemaVersion` | Yes | integer | `int` | Exactly `1` for this contract |
| `actorType` | Yes | string | `varchar` | One of `USER`, `ADMIN`, `SERVICE`, `SYSTEM`, `JOB`, `PROVIDER`, `ANONYMOUS`, `UNKNOWN`; max 32 |
| `actorId` | No | string | `uuid` | UUID; include only when known, authorized, and safe to retain |
| `action` | Yes | string | `varchar` | Lowercase dot-separated noun/verb, max 150; e.g. `order.submitted` |
| `entityType` | Yes | string | `varchar` | Stable singular logical type, max 100; no table/schema names |
| `entityId` | No | string | `uuid` | UUID when an entity exists and disclosure is permitted |
| `outcome` | Yes | string | `varchar` | One of `SUCCESS`, `FAILURE`, `DENIED`, `NOOP`; max 32 |
| `reasonCode` | Yes | string | `varchar` | Uppercase `A-Z`, digits, and underscores, max 100; use `NONE` on success/no-op when no reason applies |
| `correlationId` | Yes | string | `uuid` | UUID for the end-to-end workflow; never regenerated downstream |
| `traceId` | Yes | string | `varchar` | Opaque tracing identifier, max 255; propagate the active trace context without credentials |
| `requestId` | Yes | string | `varchar` | Opaque request/job attempt identifier, max 255; one inbound attempt or job execution |
| `beforeData` | No | object | `jsonb` | Allowlisted safe state only; omit when unavailable or not applicable |
| `afterData` | No | object | `jsonb` | Allowlisted safe state only; omit when unavailable or not applicable |
| `metadata` | Yes | object | `jsonb` | Allowlisted operational context only; may be `{}` |
| `occurredAt` | Yes | string | `timestamptz` | UTC RFC 3339 timestamp with `Z`; event occurrence time, not local time |

The JSON Schema in [`audit-event-v1.schema.json`](./audit-event-v1.schema.json) is
the machine-readable form. The ERD is the persistence baseline; JSON names map to
its snake_case columns. No cross-service foreign keys may be added for these fields.

### Explicit v1 semantics

- `actorType=USER` is an authenticated investor or end user; `ADMIN` is an
  authenticated administrator/reviewer. `SERVICE`, `SYSTEM`, `JOB`, and `PROVIDER`
  identify non-human initiators. `ANONYMOUS` and `UNKNOWN` are permitted only when
  the action was observed before identity was available; they must not be used to
  bypass authorization.
- `actorId` is the authenticated subject or approved service identity UUID only when
  permitted by the service's authorization and privacy rules. Never put an email,
  phone number, token, or provider credential in it.
- `action` names the logical operation, not a Java method, SQL statement, URL, or
  implementation detail. Use stable lowercase dot-separated names such as
  `kyc.reviewed`, `reservation.released`, or `delivery.retry-scheduled`.
- `entityType` and `entityId` identify the local logical target. A cross-service
  reference remains a logical UUID and must not become a foreign key or cross-schema
  join.
- `SUCCESS` means the intended state transition completed; `FAILURE` means it did
  not; `DENIED` means authorization/policy rejected it; `NOOP` means it was safely
  accepted as already satisfied or had no state change. Use `reasonCode` to make
  failure and denial actionable without sensitive detail.
- `reasonCode` is a stable, non-sensitive classification. Prefer names such as
  `VALIDATION_FAILED`, `NOT_FOUND`, `UNAUTHORIZED`, `DEPENDENCY_UNAVAILABLE`,
  `DUPLICATE_REQUEST`, `RETRY_EXHAUSTED`, or `RECONCILIATION_REQUIRED`. Do not put
  exception messages, stack traces, SQL, hostnames, or payloads in it.

## Correlation and propagation

`correlationId` is the workflow-level UUID. `traceId` follows the distributed tracing
context, and `requestId` identifies the specific inbound request, event delivery
attempt, retry attempt, or job execution. They are related but not interchangeable.

1. API Gateway accepts a valid `X-Correlation-Id` or creates one, returns/forwards it,
   and does not log authorization credentials. Public service requests receive the
   same value.
2. Internal REST requests, including Trading-to-Portfolio calls, forward the same
   correlation ID and current trace context. A service creates an audit record only
   in its own schema.
3. Producer-owned outbox records, events, and consumer inbox records carry the same
   correlation ID. A consumer preserves it when writing its local audit event and
   uses a new requestId for each delivery attempt.
4. Background jobs, retries, and reconciliation flows preserve the originating
   correlation ID when there is one; otherwise they create a new UUID and record the
   job/attempt identity in `requestId` and safe metadata. Retries do not create a
   second financial outcome; their audit entries must make the attempt/outcome clear.
5. A Trading-to-Portfolio workflow uses one correlation ID across both services.
   Trading writes only `trading.audit_log`; Portfolio writes only `portfolio.audit_log`.

## Safe data allowlists

`beforeData` and `afterData` may contain only these safe state keys, with string
values: `status`, `state`, `lifecycleState`, `eligibility`, `deliveryStatus`,
`settlementState`, and `reasonCode`. They are snapshots of approved state labels,
never request/response/entity copies. Omit the object if no allowlisted state exists.

`metadata` may contain only these keys: `source`, `operation`, `transport`,
`eventType`, `providerStatus`, `jobName`, `retryCount`, `attempt`, `batchSize`,
`dryRun`, and `redactionApplied`. Values must be non-sensitive strings, bounded
integers, or booleans. `metadata` is not a general-purpose payload bag.

Implementations must omit a prohibited value rather than guess a mask. Where a
safe reference is genuinely needed, use a UUID or an approved partial mask such as
`****1234` (last four digits only) for a non-secret identifier. Never mask a secret
and retain it in the same event. Do not store or log passwords, access/refresh tokens,
OTP values, API keys, secrets, raw PAN/Aadhaar, KYC document contents, full bank
account numbers, private financial payloads, unsafe provider payloads, stack traces,
or internal database details.

## Versioning and durability

- This document, its schema, and fixtures are one versioned contract. `schemaVersion`
  is an integer and must be present in every record.
- Additive optional fields or allowlisted values require compatibility review and
  updated schema/fixtures. Removing, renaming, changing a type, or changing required
  semantics requires `audit-event-v2`, migration notes, compatibility tests, and
  dependent-owner approval. Consumers of v1 must continue to read v1 during a
  documented migration window.
- Audit records are append-only. Corrections are new events referring to the same
  logical entity/correlation; records must not be updated or deleted to hide history.
  The contract does not make audit persistence transactionally coupled to every
  business write; each service must document a durable link or transactional design.

## Ownership and persistence

Each service owns its own audit table and creates its own migration. The intended
tables are `identity.audit_log`, `market_data.audit_log`, `trading.audit_log`, and
`portfolio.audit_log`; `notification_delivery.audit_log` is permitted only when
Notification persistence is approved. Each service writes only to its own schema.
No cross-schema foreign keys, cross-schema audit writes, central audit database, or
central audit microservice is required. Correlation IDs connect records logically.

Market AI has no owned write schema and uses structured operational logging. API
Gateway owns no domain audit table. The frontend creates no audit records.

## Retention and export expectations

The owning service owns retention configuration, access enforcement, indexing, archive,
purge, and recovery for its local audit table. Authorized consumers may filter by time
range, correlation ID, entity type/ID, actor ID, service, outcome, and reason code;
results must be bounded and paginated with a stable ordering (typically
`occurredAt` plus `auditId`).

Large exports must be asynchronous, access-checked at request and retrieval time,
redacted using this contract, and produce an export-audit event without embedding the
export contents. Archive and purge operations are themselves auditable. Failed
retention/export jobs must expose safe status, bounded retry, and operator recovery;
they must not silently delete records or expose provider/database details.

The repository does not approve an exact retention duration, archive medium, export
format/endpoint, authorization matrix, or purge/legal-hold policy. Service owners
must resolve those decisions before implementing migrations or export jobs.

## Implementation exclusions and review checklist

This shared layer does not add Java code, tables, migrations, repositories, business
workflow hooks, or service configuration. Before service implementation, owners must
verify: local schema ownership; append-only enforcement; safe allowlist validation;
correlation/trace/request propagation; authorization; transaction or durable-link
behavior; pagination; retention/export failure recovery; and v1 compatibility.
