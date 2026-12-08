# Research: Market Data Stock-Master Seed and Reconciliation

## Decision: Use a service-internal application/job importer

Rationale: FR-001 explicitly forbids a public import or administrator endpoint. A
Spring-managed importer can run from startup/deployment/recovery orchestration or a
future internal job trigger without widening the Gateway surface.

Alternatives considered: A public admin controller was rejected because administrator
workflows are reserved and out of scope. A database-only SQL seed was rejected because
it cannot provide row-level validation, safe reason codes, or audit summaries.

## Decision: Parse and validate document structure before any database mutation

Rationale: Jackson parsing and `stocks`/initial-catalog completeness checks can fail
without partial writes. This directly satisfies malformed-source behavior and prevents
omission reconciliation when the source is not trustworthy.

Alternatives considered: Streaming directly into inserts was rejected because malformed
documents could leave unreported partial state. A single all-or-nothing transaction was
rejected because valid rows must survive invalid rows.

## Decision: Process valid rows in deterministic order with row-isolated transactions

Rationale: Input order determines which duplicate is eligible. A `REQUIRES_NEW`
row-processing boundary (or equivalent explicit transaction template) isolates a
constraint/persistence failure while allowing valid rows to continue. A dependency
failure stops further processing without omission-based deletes.

Alternatives considered: One transaction for the complete file was rejected because it
would roll back valid rows after one bad row. Ignoring database constraints was rejected
because database uniqueness is a required final safety boundary.

## Decision: Resolve by canonical identity, then insert-or-preserve

Rationale: `(provider, exchange, symbol)` is the business lookup identity, while
`provider_instrument_code` is the persisted unique provider identity. Existing UUIDs,
fields, and timestamps remain untouched. A differing existing row is a successful
`existing-record-preserved` outcome with a conflict detail/subcount.

Alternatives considered: Upsert/update was rejected because seed data must not overwrite
administrator-owned values. Matching only by symbol was rejected because NSE and BSE
listings are distinct.

## Decision: Use the existing audit envelope and safe structured logging

Rationale: The service already owns append-only audit storage, correlation context,
reason-code constraints, and redaction behavior. The importer should emit one
`stock.imported` audit event plus bounded row/run evidence, never raw catalog payloads
or secrets.

Alternatives considered: A new audit table was rejected because it duplicates existing
service-owned audit history. Raw payload logging was rejected by the constitution and
FR-021/FR-023.

## Decision: Add a versioned Flyway migration and preserve public read contracts

Rationale: V1 creates only the schema and V2 creates audit history, so V3 can safely
create the complete stock-master table without editing applied migrations. The existing
search controller/DTO contract remains unchanged while its repository gains the
normalized `sector` field.

Alternatives considered: Editing V1 was rejected because applied migrations are
immutable. Changing public DTOs or routes was rejected as unrelated feature scope.

