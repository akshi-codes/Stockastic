# Feature Specification: Market Data Stock-Master Seed and Reconciliation

**Feature Branch**: `002-stock-master-seed-reconciliation`

**Created**: 2026-09-11

**Status**: Draft

**Input**: User description: Specify the Market Data stock-master seed and reconciliation feature from MD-US-001, the Market Data ERD, service contract, project requirements, and the approved 200-listing JSON catalog.

## Clarifications

### Session 2026-09-11

- Q: How should a valid seed row be classified when its identity exists but stored fields differ? → A: Classify it as `existing-record-preserved` and successful; include it in `successfulRows` and expose the difference as a preservation/conflict detail or subcount.
- Q: Which provider-code suffix rules are in scope? → A: The current catalog supports Yahoo only. For Yahoo, NSE provider codes use `.NS` and BSE provider codes use `.BO`; these suffix rules are provider-specific and are not universal rules for other providers. Unsupported providers MUST be rejected safely, and provider switching is out of scope for this feature.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Load the approved initial stock universe (Priority: P1)

As a Market Data service owner, I want the approved JSON catalog imported into the Market Data stock master so that public market reads have one canonical set of instruments.

**Why this priority**: The stock master is the prerequisite for dependable market search and downstream quote, history, trading, and portfolio references.

**Independent Test**: Run the importer against an empty Market Data database and verify that the 200 approved listings are available as durable stock-master records with their normalized identity and classification fields.

**Acceptance Scenarios**:

1. **Given** an empty `market_data` stock master and the approved catalog, **When** the import completes, **Then** 200 records exist, consisting of 100 NSE listings and 100 BSE listings.
2. **Given** a catalog row with all required fields and the approved initial values, **When** it is imported, **Then** its canonical provider code, symbol, name, exchange, market, sector, currency, instrument type, and active status are stored.
3. **Given** the same company appears on NSE and BSE, **When** both listings are imported, **Then** they remain two distinct instruments and neither replaces the other.

### User Story 2 - Repeat the seed safely (Priority: P1)

As a Market Data service owner, I want to rerun the approved seed without duplicate rows or destructive changes so that startup, deployment, and recovery workflows are repeatable.

**Why this priority**: Imports may be retried after restarts or operational failures, and a retry must not create duplicate instruments or undo administrator work.

**Independent Test**: Import the catalog twice, then compare row counts, identifiers, field values, and timestamps before and after the second run.

**Acceptance Scenarios**:

1. **Given** the approved catalog has already been imported, **When** it is imported again unchanged, **Then** no duplicate records are created and existing records remain unchanged.
2. **Given** an administrator has changed an existing stock-master record in PostgreSQL, **When** the original seed is imported again, **Then** the administrator's values and status remain unchanged and the run records that the existing record was preserved.
3. **Given** a later seed omits an existing record, **When** reconciliation runs, **Then** the omitted record is not deleted, deactivated, or otherwise changed.

### User Story 3 - Reject bad rows while preserving valid rows (Priority: P1)

As a Market Data service owner, I want row-level validation and failure isolation so that one malformed listing does not prevent the rest of the catalog from becoming available.

**Why this priority**: A catalog is an externalized input and must fail safely without hiding valid market coverage behind one bad row.

**Independent Test**: Submit a catalog containing valid rows, an invalid row, and a duplicate row; verify valid rows are processed, invalid rows are rejected individually, and each failure has a safe reason.

**Acceptance Scenarios**:

1. **Given** one row has a missing sector, **When** the catalog is imported, **Then** that row is rejected with a field-level validation reason and valid rows continue.
2. **Given** two rows resolve to the same provider, exchange, and listing symbol, **When** the catalog is imported, **Then** only one deterministic occurrence can be accepted and the other is rejected as a duplicate input row.
3. **Given** the catalog is malformed before row processing, **When** import starts, **Then** no rows are written, the run is marked failed with a safe structural reason, and the input is not logged verbatim.

### User Story 4 - Prove what happened without exposing secrets (Priority: P2)

As an operator, I want a safe import summary and audit evidence so that I can determine what source was processed, when it ran, what succeeded, and why rows failed.

**Why this priority**: Stock-master changes affect public market reads and must be diagnosable and reviewable without exposing provider payloads or credentials.

**Independent Test**: Complete a successful, partial, and dependency-failed run and inspect structured operational evidence and the Market Data audit record for safe, complete summaries.

**Acceptance Scenarios**:

1. **Given** an import run completes, **When** its evidence is inspected, **Then** it includes source, import time, total rows, successful rows, rejected rows, correlation/run context, and a completion outcome.
2. **Given** rows are rejected, **When** the failure evidence is inspected, **Then** it identifies row number or stable row identity, field/reason code, and retryability without including raw provider payloads, credentials, or secrets.
3. **Given** persistence is unavailable, **When** import attempts to run, **Then** the run is classified as retryable, no omission-based reconciliation occurs, and the evidence contains only a safe dependency failure reason.

### Edge Cases

- A catalog has a missing, empty, or non-array `stocks` member, invalid JSON, or an unreadable source file: fail the run before writes and report a safe structural/source reason.
- A row contains whitespace, lower-case values, or non-canonical casing: trim and normalize only fields for which normalization is defined; reject values that remain invalid.
- A BSE symbol contains leading zeroes: preserve it as a string and never coerce it to a number.
- The same company has different NSE and BSE listings: treat each exchange listing as a separate instrument.
- The provider code is duplicated, does not match the provider/exchange/listing identity, or is associated with a different existing record: reject the conflicting row and preserve database state.
- An exact duplicate row occurs in one input: accept the first occurrence in deterministic input order and reject later occurrences with a duplicate reason.
- A later seed contains a new listing: insert it if its identity is valid; existing listings remain untouched.
- A later seed contains a changed name, sector, or status for an existing identity: preserve the PostgreSQL value and record a non-destructive existing-record conflict/no-op.
- An existing database record is inactive: do not reactivate it through seed import.
- A row violates a database constraint after passing input validation: reject that row, continue where safe, and report a persistence reason without leaking database details.
- An import process restarts after partial progress: rerunning the same catalog converges to the same set of records without duplicates or destructive changes.
- The catalog has fewer or more than 200 rows: accept the approved initial file only when it has exactly 200 rows with 100 NSE and 100 BSE listings; future approved seed files may have a different declared size but must still satisfy row and identity validation.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The Market Data Service MUST support an internal/job-boundary import of the approved JSON catalog and MUST NOT add a public import endpoint or an administrator endpoint for this feature.
- **FR-002**: The approved initial source MUST be `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`; it contains 200 exchange listings: 100 NSE and 100 BSE.
- **FR-003**: Each input row MUST include and normalize `provider`, `providerInstrumentCode`, `symbol`, `name`, `exchange`, `market`, `sector`, `currency`, `instrumentType`, and `status`. `sector` is mandatory and MUST remain available to the existing stock-search sector filter.
- **FR-004**: For the initial catalog, normalized values MUST be `provider=yahoo`, `market=INDIA`, `currency=INR`, `instrumentType=EQUITY`, and `status=ACTIVE`.
- **FR-005**: Normalization MUST trim surrounding whitespace, apply the approved canonical casing, preserve meaningful punctuation and leading zeroes, and reject blank or non-canonical values that cannot be safely normalized.
- **FR-006**: The importer MUST treat the identity of a listing as the tuple `(provider, exchange, symbol)`. NSE and BSE are separate identities even when their company names match.
- **FR-007**: `providerInstrumentCode` MUST be a canonical, non-blank representation of the provider namespace, exchange, and provider listing code, and MUST be unique for the identity tuple. Initial examples include `YAHOO:NSE:RELIANCE.NS` and `YAHOO:BSE:500325.BO`.
- **FR-008**: The approved initial catalog MUST validate that every provider code matches its normalized provider and exchange namespace, that Yahoo NSE/BSE listing suffixes are correct, and that no provider/exchange/symbol identity or provider code is duplicated. The current catalog supports Yahoo only; unsupported providers MUST be rejected safely, and provider switching is out of scope.
- **FR-009**: The importer MUST validate the catalog structure before mutation and MUST validate each row independently. A rejected row MUST NOT prevent valid rows from being processed.
- **FR-010**: Required-field validation MUST cover non-blank provider code, symbol, name, exchange, market, sector, currency, instrument type, and status; supported value validation MUST cover the approved exchanges, provider, market, currency, instrument type, status, and provider-code format.
- **FR-011**: The durable stock-master record MUST align with the `MARKET_STOCK` ER definition: service-owned UUID identifier, provider instrument code, symbol, name, exchange, market, sector, currency, instrument type, status, creation time, and update time. The scaffold's `displayName` concept MUST map to the ERD's `name`; `sector` MUST NOT be dropped.
- **FR-012**: The catalog's `provider` MUST participate in normalization and identity validation. The current catalog supports Yahoo only, so `yahoo + NSE` MUST resolve to a provider code ending in `.NS` and `yahoo + BSE` MUST resolve to a provider code ending in `.BO`; these suffix rules MUST NOT be generalized to all providers. Unsupported providers MUST be rejected safely, and provider switching is out of scope. Because the approved `MARKET_STOCK` ER definition represents provider identity through `provider_instrument_code` and does not define a separate provider column, the canonical provider namespace MUST be retained in that code unless the ERD is separately approved for change.
- **FR-013**: The Market Data migration MUST create the complete stock-master table in the `market_data` schema, with required-column constraints and uniqueness enforcement sufficient to prevent duplicate provider codes and duplicate provider/exchange/listing identities. It MUST leave the existing audit history intact and MUST use a new versioned migration rather than editing an applied migration.
- **FR-014**: Repository behavior MUST resolve existing records by their canonical provider/exchange/listing identity before persistence and MUST preserve the existing UUID on repeat import. It MUST not create a new UUID for an already known identity.
- **FR-015**: Reconciliation MUST be deterministic and idempotent with insert-or-preserve semantics: insert a valid missing identity; no-op an identical existing identity; preserve and report a conflict when a valid seed row differs from an existing database row; never overwrite an existing row through seed import.
- **FR-016**: Reconciliation MUST be non-destructive when a later seed omits a record. Omission MUST NOT delete, deactivate, or alter any existing stock-master record.
- **FR-017**: Import processing MUST be restart-safe. A retry after a process restart, duplicate delivery, or partial completion MUST converge without duplicate records and without undoing administrator changes.
- **FR-018**: Row outcomes MUST distinguish at least inserted, unchanged/no-op, existing-record-preserved, rejected-validation, rejected-duplicate, and rejected-persistence outcomes. A valid row whose identity matches an existing record but whose fields differ MUST be classified as existing-record-preserved and counted as successful, with the difference exposed as a preservation/conflict detail or subcount. True input or identity conflicts that prevent acceptance remain rejected outcomes. The run summary MUST report total rows, successful rows, rejected rows, and useful subcounts.
- **FR-019**: The importer MUST continue after an invalid or duplicate row. A database or configuration dependency failure MAY stop further processing when safe progress cannot be guaranteed, but it MUST not trigger deletion, deactivation, or broad rollback based on omissions.
- **FR-020**: Each run MUST produce safe structured evidence containing source identifier, catalog version when available, import start/completion time, total rows, successful rows, rejected rows, inserted/no-op/preserved subcounts, outcome, correlation/run identifier, and retryability.
- **FR-021**: Each rejected row MUST have a safe reason code and a bounded human-readable reason. Evidence MAY identify input row number, provider code, or normalized identity, but MUST NOT record raw provider payloads, credentials, access tokens, or secrets.
- **FR-022**: The import operation MUST emit the approved Market Data audit action `stock.imported` with the job/source actor, batch or catalog target, timestamp, outcome, correlation context, schema version, safe counts, and safe reason metadata. Audit history MUST remain append-only.
- **FR-023**: Import source configuration and any provider credentials MUST come from externalized configuration. The importer and its diagnostics MUST never print credential values or raw provider responses.
- **FR-024**: PostgreSQL MUST be the durable runtime source of truth after initial import. Redis, caches, or input files MUST NOT become the authoritative stock-master store.
- **FR-025**: Existing public Market Data read routes and the canonical `/api/v1/market/stocks` search contract MUST remain unchanged. The `sector` search capability MUST continue to operate against the normalized stock-master sector value.
- **FR-026**: This feature MUST not change unrelated frontend, Gateway, Trading, Portfolio, or market-search contracts. The future `/api/v1/admin/market/stocks/**` command surface remains reserved and out of scope.

### Data Identity and Uniqueness Rules

| Rule | Required behavior |
| --- | --- |
| Listing identity | `(provider, exchange, symbol)` identifies one exchange listing. |
| Provider code | `providerInstrumentCode` is the canonical persisted identity and must be unique. |
| Cross-exchange listing | Same company on NSE and BSE is two records, with distinct exchange and provider code. |
| Input duplicate | First valid occurrence in deterministic file order is eligible; later occurrences are rejected and do not mutate the first. |
| Existing record | Match by canonical identity; preserve its UUID and PostgreSQL values. |
| Database enforcement | Required uniqueness and not-null rules must prevent duplicate or incomplete stock-master rows. |

### Validation Rules

The importer MUST reject a row when any of the following applies:

- Required field is absent, null, blank after trimming, or outside its supported length/character rules.
- `provider` is not the configured/approved provider for the source, or is inconsistent with `providerInstrumentCode`.
- `providerInstrumentCode` is malformed, does not match the provider and exchange namespace, or is duplicated in the file or database identity space.
- `symbol` is not a string-safe listing symbol, including loss of leading zeroes for BSE codes.
- `name` or `sector` is missing. Sector MUST be treated as business data, not an optional display decoration.
- `exchange`, `market`, `currency`, `instrumentType`, or `status` is not an approved normalized value for the initial catalog.
- The row conflicts with another row's canonical identity or provider code.

Structural source failures, such as invalid JSON or a missing `stocks` array, MUST fail the run before any row mutation. Initial-catalog completeness validation MUST require exactly 200 rows split 100/100 by exchange and MUST fail safely if that approved source is truncated or unexpectedly expanded.

The current catalog supports Yahoo only. For this provider, the canonical code format is `UPPER(provider):UPPER(exchange):providerListingCode`; the input provider remains normalized as `yahoo`, while the code namespace is `YAHOO`. Yahoo NSE provider listing codes use the `.NS` suffix and Yahoo BSE provider listing codes use the `.BO` suffix. These suffix rules are not universal provider rules. BSE numeric symbols and codes remain strings, including leading zeroes. The importer MUST reject unsupported providers safely and MUST reject a row whose code cannot be reconciled with its provider, exchange, and listing symbol. Provider switching is out of scope for this feature.

### Reconciliation and Import Summary

For each valid row, the importer evaluates the canonical identity in deterministic input order:

1. If no matching PostgreSQL record exists, insert one complete `MARKET_STOCK` record.
2. If a matching record has the same normalized values, record an idempotent no-op.
3. If a matching record differs, preserve the PostgreSQL record, record an existing-record-preserved conflict, and do not update fields or timestamps.
4. Never act on omission as a delete or deactivate instruction.

`successfulRows` includes rows inserted, unchanged, or safely preserved after identity resolution. `rejectedRows` includes validation, duplicate, true identity-conflict, and persistence failures that prevent the row from being accepted. The summary MUST also expose inserted, unchanged, preserved, preservation/conflict, and reason-coded rejected subcounts so an operator can distinguish a healthy repeat from a partially accepted file.

### Safe Failure and Audit Evidence

Safe reason codes MUST be stable and non-sensitive, including at least `SOURCE_UNREADABLE`, `MALFORMED_CATALOG`, `INVALID_ROW`, `MISSING_REQUIRED_FIELD`, `INVALID_ENUM_VALUE`, `INVALID_PROVIDER_CODE`, `DUPLICATE_INPUT`, `IDENTITY_CONFLICT`, `PERSISTENCE_FAILURE`, and `DEPENDENCY_UNAVAILABLE`. Messages MUST be suitable for logs and operations without containing raw input or secrets.

An import run with valid rows and rejected rows is a completed partial run, not an excuse to hide the accepted rows. A source-structure or dependency failure that prevents reliable processing is a failed/retryable run and MUST leave existing data unchanged except for any safely committed inserts already reported in the run evidence. Re-running the same source MUST safely converge.

The audit record and operational evidence MUST include source, import time, total rows, successful rows, rejected rows, outcome, reason summary, correlation/run context, actor type (`JOB` or `SYSTEM`), and the catalog version or safe source fingerprint when available. They MUST exclude raw provider payloads, credentials, access tokens, database passwords, and secret configuration values.

### Acceptance Criteria

- **AC-001**: A clean import of the approved catalog produces exactly 200 durable stock-master records: 100 NSE and 100 BSE, with no duplicate provider code or `(provider, exchange, symbol)` identity.
- **AC-002**: Every approved row persists all ten normalized catalog fields, including non-null `sector`; the durable record also has a stable UUID and creation/update timestamps.
- **AC-003**: The entity, migration, repository behavior, and importer represent the complete `MARKET_STOCK` ER definition; no implementation path relies on the scaffold-only `displayName` or drops `sector`.
- **AC-004**: Repeating the identical import leaves record count, UUIDs, business fields, and timestamps unchanged and produces only no-op evidence for existing rows.
- **AC-005**: After an administrator changes an existing row, re-importing the original seed does not overwrite, reactivate, delete, or deactivate that row and records its preservation.
- **AC-006**: A later seed that omits a row leaves that row present and unchanged in PostgreSQL.
- **AC-007**: A catalog with invalid rows imports every valid row that can be safely persisted, rejects each invalid row individually, and reports safe reason codes and row context.
- **AC-008**: A malformed catalog fails before mutation; a database/configuration outage is reported as a safe retryable failure; neither case logs raw payloads or secrets.
- **AC-009**: Every completed or failed run produces evidence with source, import time, total rows, successful rows, rejected rows, outcome, and correlation/run context, plus a Market Data audit event using `stock.imported`.
- **AC-010**: Public stock search continues to support `sector` filtering and no unrelated frontend, Gateway, Trading, Portfolio, or Market Data read contract changes are introduced.

### Key Entities

- **Stock master listing**: One canonical Market Data instrument for one provider, exchange, and listing symbol. It carries provider code, symbol, name, exchange, market, sector, currency, instrument type, status, and lifecycle timestamps.
- **Catalog row**: One normalized candidate listing from the approved JSON source, with its source position and safe validation outcome.
- **Import run**: One attempt to process one catalog source, identified by source, catalog version/fingerprint, run/correlation context, timestamps, counts, outcome, and safe failure summary.
- **Audit evidence**: Append-only Market Data evidence for the import action and its safe outcome; it contains operational metadata, not raw provider payloads.

### Implementation Alignment Constraints

The current `StockMaster` Java entity is an incomplete scaffold. The implementation plan derived from this specification MUST align the service artifacts as follows:

| Current scaffold concern | Required final design |
| --- | --- |
| `id` only | Map the service identifier to ERD `stock_id` and preserve it across re-imports. |
| `symbol` and `displayName` only | Replace the display-name concept with ERD `name`; do not use `displayName` as a substitute column. |
| Missing provider identity | Add/map `providerInstrumentCode` as the canonical ERD identity and use the normalized provider in importer validation. |
| Missing classification/lifecycle fields | Add/map `exchange`, `market`, `sector`, `currency`, `instrumentType`, `status`, `createdAt`, and `updatedAt`. |
| Generic repository save | Resolve by canonical provider identity before insert, preserve existing records, and make repeat imports no-op or safely report preservation. |
| Schema-only migration | Add a versioned migration for the complete `MARKET_STOCK` record, required constraints, and uniqueness behavior without editing prior migrations. |

The importer, entity mapping, migration, and repository behavior MUST agree on names, nullability, identity, and timestamp semantics. Public read/search DTO changes are not part of this feature; the existing sector search must consume the persisted `sector` value.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of the 200 approved initial rows that satisfy the catalog rules are accepted on a clean import, with exactly 100 NSE and 100 BSE records.
- **SC-002**: After any number of repeated imports of the same catalog, duplicate stock-master identities remain at zero and existing row values remain unchanged unless changed by an authorized future administrator workflow.
- **SC-003**: In a mixed-validity test catalog, 100% of valid rows are processed independently of invalid rows, and 100% of rejected rows have a stable safe reason and row context.
- **SC-004**: 100% of import runs expose source, import time, total rows, successful rows, rejected rows, outcome, and correlation/run context in safe operational evidence and audit evidence.
- **SC-005**: 100% of seed re-imports after administrator changes preserve those changes, including name, sector, status, exchange identity, and other stock-master fields.
- **SC-006**: The approved 200-row catalog import completes within 30 seconds in the supported run environment, excluding environment startup and source-transfer time.
- **SC-007**: 100% of reviewed import logs and audit records contain zero raw provider payloads, credentials, access tokens, or secrets.
- **SC-008**: Existing sector-based stock searches continue to return the correct matching listings after import, with no regression to the canonical public search contract.

## Assumptions

- The supplied JSON file is the approved initial seed source and its 200 rows are authoritative only for initial discovery, not for ongoing administrator-owned state.
- PostgreSQL is available for runtime import verification; the local no-database profile remains suitable for unrelated service startup but cannot prove stock-master persistence.
- The Market Data service owns the `market_data` schema, migrations, stock master, and audit history; other services consume approved contracts and do not access this schema directly.
- The current catalog supports Yahoo only. Yahoo NSE codes use `.NS` and Yahoo BSE codes use `.BO`; these suffix rules are provider-specific, unsupported providers are rejected safely, and provider switching is out of scope. Provider identity is represented durably by the ERD-defined `provider_instrument_code`; the normalized input provider remains mandatory even though the current ERD does not define a separate provider column.
- Administrator workflows will later be the only supported path for stock-master updates, activation, deactivation, and deletion rules. Those workflows are not implemented here.
- A seed import is an additive/reconciliation input. It is never an instruction to delete or deactivate omitted records.
- The importer may use safe catalog metadata such as catalog version, source name, row counts, and a non-secret fingerprint for evidence.
- Stable reason codes and bounded messages are sufficient for operational diagnosis; raw payload inspection is intentionally excluded.

## Dependencies

- `docs/userstories/market-data/MD-US-001` for the user story and scope boundary.
- `docs/architecture/ERD-mermaid-code.mmd` for the complete `MARKET_STOCK` shape and `sector` field.
- `contracts/services/market-data-service.md` for service ownership, PostgreSQL source-of-truth rules, canonical sector search, and deferred admin route.
- `docs/requirements/PROJECT-REQUIREMENTS.md` for stock search fields, Market Data ownership, and deferred stock-master administration.
- `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json` for the approved 200-listing initial catalog.
- Existing Market Data audit envelope and redaction behavior, including the service-owned append-only audit history.
- PostgreSQL, Flyway-managed schema evolution, and the configured Market Data runtime profile.

## Out of Scope

- Public import APIs, public stock-master APIs, or the reserved `/api/v1/admin/market/stocks/**` administrator command surface.
- Administrator create, edit, activate, deactivate, delete, or bulk-upload workflows.
- Provider licensing, quote ingestion, price history, indicators, rankings, scanner results, WebSocket delivery, and candle/outbox processing.
- Changes to frontend behavior, Gateway routes, Trading, Portfolio, Identity, or the existing Market Data search contract.
- Deletion, deactivation, or automatic status changes based solely on seed omission.
- Raw provider payload retention, secret storage, or provider credential management.

## Repository References

- `docs/userstories/market-data/MD-US-001` — source user story and current stock-master scope.
- `docs/architecture/ERD-mermaid-code.mmd` — `MARKET_STOCK` entity, including `sector`.
- `contracts/services/market-data-service.md` — Market Data ownership, PostgreSQL truth, public reads, sector search, and deferred admin route.
- `docs/requirements/PROJECT-REQUIREMENTS.md` — stock-search inputs and Market Data/admin requirements.
- `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json` — approved initial seed with 200 rows.
- `services/market-data-service/src/main/java/com/stockastic/marketdata/entity/StockMaster.java` — incomplete scaffold to be aligned during implementation.
- `services/market-data-service/src/main/resources/db/migration` — current schema/audit migrations; stock-master migration is feature work.
