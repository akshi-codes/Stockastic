---

description: "Dependency-ordered implementation tasks for stock-master seed and reconciliation"
---

# Tasks: Market Data Stock-Master Seed and Reconciliation

**Input**: Design documents from `/specs/002-stock-master-seed-reconciliation/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/stock-master-import-contract.md`, and `quickstart.md`

**Tests**: Required by the feature specification, plan, acceptance criteria, and quickstart. Tests are listed before implementation within each story.

**Scope boundary**: The importer is an internal/application or job boundary. Do not add a public import route, an administrator route, or changes to unrelated services/contracts.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Establish the feature-local implementation and verification surface without changing public behavior.

- [X] T001 [P] Confirm Java 21, Spring Boot 4, Flyway, PostgreSQL, Jackson, Bean Validation, and JUnit support for the importer in `services/market-data-service/pom.xml`
- [X] T002 [P] Verify the approved source is valid JSON with an array-valued `stocks` member and preserve BSE codes as strings in `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`
- [X] T003 [P] Create the feature-local importer package structure and test package structure under `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/` and `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/`
- [X] T004 [P] Record the internal trigger/source configuration contract and database-profile assumptions in `services/market-data-service/README.md`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Build the durable schema, complete entity mapping, shared identity APIs, and safe configuration primitives required by every user story.

**Critical**: No user story implementation is complete until this phase is finished.

- [X] T005 Create the new immutable Flyway migration for the complete `market_data.stock_master` table, required non-null/check constraints, unique provider-code constraint, and unique `(provider, exchange, symbol)` representation in `services/market-data-service/src/main/resources/db/migration/V3__create_market_stock.sql`
- [X] T006 Replace the scaffold-only `displayName` mapping with the full `StockMaster` ERD fields, UUID/timestamp semantics, column names, and lifecycle accessors in `services/market-data-service/src/main/java/com/stockastic/marketdata/entity/StockMaster.java`
- [X] T007 Add repository queries for canonical provider/exchange/symbol identity and provider instrument code, while retaining existing read behavior, in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`
- [X] T008 Add externalized import source, approved-provider, initial-catalog-size, and processing configuration with validation and no secret values in `services/market-data-service/src/main/java/com/stockastic/marketdata/config/MarketDataProperties.java`
- [X] T009 Wire safe default import configuration for local/database profiles and environment overrides in `services/market-data-service/src/main/resources/application.yml`, `services/market-data-service/src/main/resources/application-database.yml`, and `services/market-data-service/src/main/resources/application-local.yml`
- [X] T010 Define normalized catalog-row, catalog-document, identity-key, row-outcome, safe-reason-code, and import-summary models in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/`
- [X] T011 Define bounded importer exceptions and dependency-failure classification without exposing parser, SQL, source payload, or secret details in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/exception/`
- [X] T012 Add the row-isolated transaction boundary and repository adapter contracts needed for `REQUIRES_NEW` processing in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRepositoryAdapter.java`

**Checkpoint**: Flyway can create the complete stock-master table, the entity/repository agree on identity and timestamps, and importer configuration/models are available without widening the HTTP boundary.

---

## Phase 3: User Story 1 - Load the approved initial stock universe (Priority: P1) 🎯 MVP

**Goal**: Import the approved 200-listing JSON catalog into PostgreSQL as complete, normalized stock-master records, with NSE and BSE listings represented separately.

**Independent Test**: Run the internal importer against an empty database and verify 200 durable rows, split 100 NSE/100 BSE, complete normalized fields, unique identities, non-null sectors, and lifecycle timestamps.

### Tests for User Story 1

- [X] T013 [P] [US1] Add a catalog fixture/contract test proving the approved resource has 200 rows, 100 NSE rows, 100 BSE rows, required fields, Yahoo namespaces, and string-safe BSE codes in `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/ApprovedStockCatalogTest.java`
- [X] T014 [P] [US1] Add an empty-database integration test that runs the internal import and verifies 200 rows, exchange counts, complete fields, unique provider codes, and distinct cross-exchange identities in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterInitialImportIntegrationTest.java`
- [X] T015 [P] [US1] Add a migration/entity integration test for `stock_id`, `name`, `sector`, provider code, constraints, and immutable creation/update timestamps in `services/market-data-service/src/test/java/com/stockastic/marketdata/repository/StockMasterSchemaIntegrationTest.java`

### Implementation for User Story 1

- [X] T016 [US1] Implement Jackson document parsing with source readability checks, `stocks` array enforcement, catalog metadata/fingerprint capture, and no raw-payload logging in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockCatalogParser.java`
- [X] T017 [US1] Implement field normalization and initial-catalog validation for provider, provider code, symbol, name, exchange, market, sector, currency, instrument type, and status in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/validation/StockCatalogRowValidator.java`
- [X] T018 [US1] Implement the normalized-row-to-`StockMaster` factory with provider namespace, exchange listing, status, stable UUID generation on insert, and timestamp initialization in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterFactory.java`
- [X] T019 [US1] Implement insert-or-resolve behavior for a missing canonical identity using the repository adapter and database uniqueness as the final safety boundary in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java`
- [X] T020 [US1] Implement the internal/application-boundary importer that validates the complete source before mutation, processes rows in deterministic order, and returns an initial import summary in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`
- [X] T021 [US1] Add the internal runner/job entrypoint that invokes the importer only when explicitly configured and never exposes an HTTP controller or Gateway route in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImportJob.java`

**Checkpoint**: A clean import of the approved catalog is independently demonstrable and satisfies AC-001 through AC-003.

---

## Phase 4: User Story 2 - Repeat the seed safely (Priority: P1)

**Goal**: Make repeated, retried, and partial imports converge without duplicates, overwrites, reactivation, deletion, or omission-based reconciliation.

**Independent Test**: Import the catalog twice, modify one persisted record as an administrator, rerun it, and run a later catalog that omits a record; compare counts, UUIDs, fields, and timestamps before and after.

### Tests for User Story 2

- [X] T022 [P] [US2] Add a repeat-import integration test proving unchanged records retain UUIDs, fields, `created_at`, and `updated_at`, with `UNCHANGED` outcomes and zero duplicates in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterRepeatImportIntegrationTest.java`
- [X] T023 [P] [US2] Add an administrator-change preservation test proving changed name, sector, status, and other persisted values are not overwritten and produce `EXISTING_RECORD_PRESERVED` outcomes in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterPreservationIntegrationTest.java`
- [X] T024 [P] [US2] Add an omission-safety and restart/retry test proving omitted records remain unchanged and partial progress can be safely retried in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterOmissionAndRetryIntegrationTest.java`

### Implementation for User Story 2

- [X] T025 [US2] Compare normalized seed values with the resolved PostgreSQL record and return `UNCHANGED` or successful `EXISTING_RECORD_PRESERVED` without calling an update path in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java`
- [X] T026 [US2] Add explicit preservation/conflict detail and successful/rejected subcount accumulation to the import summary in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/ImportSummary.java`
- [X] T027 [US2] Ensure source reconciliation iterates only over input rows and contains no delete, deactivate, reactivate, or omission mutation logic in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`
- [X] T028 [US2] Handle duplicate delivery, unique-constraint races, and process restart retries as convergent insert-or-preserve outcomes while retaining the existing UUID in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java`

**Checkpoint**: Repeat, administrator-preservation, omission, and restart scenarios are independently demonstrable and satisfy AC-004 through AC-006.

---

## Phase 5: User Story 3 - Reject bad rows while preserving valid rows (Priority: P1)

**Goal**: Reject malformed rows deterministically with safe reasons while continuing to process valid rows; fail malformed documents before any mutation.

**Independent Test**: Submit valid, invalid, duplicate, provider-code-conflict, malformed, and persistence-failure cases and verify valid rows continue with bounded, reason-coded outcomes.

### Tests for User Story 3

- [X] T029 [P] [US3] Add unit tests for trimming, canonical casing, enum/required-field validation, provider-code namespace/suffix rules, punctuation, and BSE leading-zero preservation in `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/validation/StockCatalogRowValidatorTest.java`
- [X] T030 [P] [US3] Add a mixed-validity integration test proving valid rows are inserted, missing-sector rows are rejected, and later duplicate identities are rejected in deterministic input order in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterMixedValidityIntegrationTest.java`
- [X] T031 [P] [US3] Add a malformed-source test proving invalid JSON, missing/empty/non-array `stocks`, and invalid initial catalog counts fail before any stock-master mutation in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterMalformedSourceIntegrationTest.java`
- [X] T032 [P] [US3] Add a persistence/dependency-failure test proving row outcomes are safe and retryable, processing stops when progress is unsafe, and omission never causes deletion/deactivation in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterPersistenceFailureIntegrationTest.java`

### Implementation for User Story 3

- [X] T033 [US3] Implement stable safe reason codes, bounded messages, field-level validation details, and row-number/identity context in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/validation/StockCatalogValidationResult.java`
- [X] T034 [US3] Implement deterministic first-occurrence tracking for canonical identity and provider-code duplicates, including true identity-conflict classification, in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/validation/StockCatalogDuplicateTracker.java`
- [X] T035 [US3] Add structural validation as a pre-mutation gate while keeping row validation independent and allowing valid rows to continue in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`
- [X] T036 [US3] Translate database constraint, unreadable-source, configuration, and dependency exceptions into `REJECTED_PERSISTENCE` or retryable run outcomes without leaking SQL/provider details in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`

**Checkpoint**: Mixed-validity, malformed-source, duplicate, identity-conflict, and persistence-failure scenarios are independently demonstrable and satisfy AC-007 and AC-008.

---

## Phase 6: User Story 4 - Prove what happened without exposing secrets (Priority: P2)

**Goal**: Produce complete, safe structured run evidence and the append-only `stock.imported` audit event while preserving the public read/search contract.

**Independent Test**: Inspect successful, partial, malformed, and dependency-failed runs for source, counts, outcome, correlation context, retryability, safe reasons, and redacted audit metadata; verify sector search still works.

### Tests for User Story 4

- [X] T037 [P] [US4] Add run-summary tests for successful, partial, malformed, and dependency-failed imports covering source, fingerprint/version, timestamps, counts, subcounts, outcome, correlation/run ID, and retryability in `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/StockImportSummaryTest.java`
- [X] T038 [P] [US4] Add audit/redaction tests proving `stock.imported` uses JOB/SYSTEM context and safe metadata while excluding raw rows, payloads, credentials, tokens, passwords, and provider responses in `services/market-data-service/src/test/java/com/stockastic/marketdata/audit/StockImportAuditRedactionTest.java`
- [X] T039 [P] [US4] Add a public-read contract regression test proving `/api/v1/market/stocks` sector filtering reads the persisted non-null sector and that no import/admin route is exposed in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockSearchSectorContractTest.java`

### Implementation for User Story 4

- [X] T040 [US4] Complete the import evidence model with source identifier, catalog version/fingerprint, start/completion times, all row/subcounts, outcome, correlation/run context, actor type, and retryability in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/ImportSummary.java`
- [X] T041 [US4] Emit one safe structured completion/failure log per run and bounded row-level diagnostics without raw provider payloads or secret configuration values in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`
- [X] T042 [US4] Adapt the existing audit envelope/context for internal JOB/SYSTEM import actor metadata and append `MarketDataAuditAction.STOCK_IMPORTED` with safe counts/reasons, target, schema version, and correlation data in `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditEventService.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditRequestContext.java`
- [X] T043 [US4] Add import-specific audit metadata redaction and verify the existing append-only audit boundary is reused without editing applied migrations in `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditRedactor.java` and `services/market-data-service/src/main/resources/db/migration/V2__create_market_data_audit_log.sql`
- [X] T044 [US4] Preserve the existing stock controller/DTO route surface and ensure the repository/search implementation consumes normalized `sector` without changing public contracts in `services/market-data-service/src/main/java/com/stockastic/marketdata/controller/StockController.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/StockResponse.java`, and `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`

**Checkpoint**: Operational evidence, audit evidence, redaction, retryability, and sector-search compatibility are independently demonstrable and satisfy AC-009 and AC-010.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Verify performance, documentation, regression safety, and the feature quickstart across the completed implementation.

- [X] T045 [P] Add a bounded 200-row performance test and verify the approved import completes within 30 seconds excluding startup/source transfer in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterImportPerformanceTest.java`
- [X] T046 [P] Document internal import invocation, database prerequisites, evidence inspection, retry behavior, and the no-public-endpoint boundary in `services/market-data-service/README.md` and `specs/002-stock-master-seed-reconciliation/quickstart.md`
- [X] T047 [P] Review importer logging, configuration binding, and source handling for secret/raw-payload exposure and document the result in `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/StockImportSecurityReviewTest.java`
- [X] T048 Run the full Market Data Maven test suite and resolve regressions without changing unrelated service contracts using `services/market-data-service/mvnw.cmd`


---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 Setup**: No implementation dependency; T001-T004 can proceed in parallel.
- **Phase 2 Foundational**: Depends on Setup; T005-T012 establish the schema, entity, identity APIs, configuration, and transaction boundary required by all stories.
- **Phase 3 User Story 1**: Depends on Phase 2 and is the MVP increment. T013-T015 can be written in parallel; implementation follows the parser/validator/factory/repository order in T016-T021.
- **Phase 4 User Story 2**: Depends on the US1 importer and row processor; preservation/retry behavior extends the same reconciliation path.
- **Phase 5 User Story 3**: Depends on the US1 parser/validator and the US2 row-isolated processor; validation and failure isolation then harden that path.
- **Phase 6 User Story 4**: Depends on the completed run/outcome model and processing behavior from US1-US3, plus the existing audit/redaction infrastructure.
- **Phase 7 Polish**: Depends on all desired stories and their tests being complete.

### User Story Completion Order

1. **US1 (P1)** — clean approved-catalog import and durable stock-master records.
2. **US2 (P1)** — idempotent repeat, preservation, omission safety, and restart convergence.
3. **US3 (P1)** — row isolation, structural gating, deterministic duplicates, and safe rejection.
4. **US4 (P2)** — evidence, audit, redaction, and unchanged public sector-search compatibility.

US1, US2, and US3 share the importer core and are therefore best delivered in the order above. Their test fixtures can be prepared in parallel after their prerequisites are available.

### Parallel Execution Examples

**After Setup**:

- T005 migration, T006 entity mapping, T007 repository queries, and T008 configuration/model work can be split across contributors once their field names are agreed.

**User Story 1**:

- T013 catalog contract tests, T014 clean-import integration tests, and T015 schema integration tests can be written in parallel.
- After the tests exist, T016 parser and T017 validator can proceed in parallel; T018 follows their normalized model, then T019-T021 complete persistence and the internal trigger.

**User Story 2**:

- T022 repeat-import, T023 preservation, and T024 omission/retry tests can be written in parallel.
- T026 summary subcounts and T027 omission-safety checks can proceed in parallel after T025 establishes preserve/no-op classification.

**User Story 3**:

- T029 validator unit tests, T030 mixed-validity tests, T031 malformed-source tests, and T032 persistence-failure tests can be written in parallel.
- T033 validation-result modeling and T034 duplicate tracking can proceed in parallel before T035-T036 integrate them into the importer.

**User Story 4**:

- T037 summary tests, T038 audit/redaction tests, and T039 public-search regression tests can be written in parallel.
- T041 logging/evidence and T044 public-contract safeguards can proceed in parallel; T042-T043 depend on the existing audit envelope and redactor APIs.

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 Setup.
2. Complete Phase 2 Foundational.
3. Implement and run Phase 3 User Story 1.
4. Validate exactly 200 durable records, with 100 NSE and 100 BSE, against the independent test criteria.
5. Stop for review/demo before adding preservation, failure-isolation, and evidence refinements.

### Incremental Delivery

1. Setup + Foundational → schema and importer foundation ready.
2. US1 → clean initial catalog import MVP.
3. US2 → safe reruns and administrator-value preservation.
4. US3 → mixed-validity and dependency-failure safety.
5. US4 → operational evidence, audit, redaction, and public-contract regression proof.
6. Polish → performance and quickstart verification.

### Definition of Done for This Task List

- Every task has a checkbox, sequential ID, required story label where applicable, and an exact file path.
- Each user story has an independent test criterion and tests covering its acceptance scenarios.
- No task adds a public import/admin endpoint, edits V1/V2 migrations, writes another service schema, or introduces omission-based deletion/deactivation.
- The final Maven test suite and the quickstart evidence checks pass.

---

## Phase 8: Convergence

**Purpose**: Close the remaining provider-scope, identity, failure-evidence, transaction-recovery, and PostgreSQL verification gaps for feature 002 without changing public boundaries or applied migrations.

- [X] T049 [US1/US2] Implement canonical Yahoo NSE/BSE identity resolution for the unchanged tuple `(provider, exchange, symbol)`, using `.NS` only for Yahoo/NSE and `.BO` only for Yahoo/BSE while keeping provider-specific mapping out of generic repository code. The importer/adapter boundary must translate IdentityKey into the provider-specific canonical code; StockRepository must only perform generic lookup using the resolved code and must contain no .NS/.BO branching. prove both exchange identities resolve to existing records and preserve UUIDs in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/JpaStockImportRepositoryAdapter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/IdentityKey.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterIdentityResolutionIntegrationTest.java` (partial)
- [X] T050 [US1/US3] Make provider-specific validation explicit: accept only the current Yahoo catalog rules (`yahoo + NSE` → `.NS`, `yahoo + BSE` → `.BO`), reject unsupported providers with the approved INVALID_PROVIDER_CODE reason, unless a new reason code is explicitly added to the specification and audit contract, and add focused valid/invalid Yahoo NSE and BSE tests without introducing universal suffix rules in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/validation/StockCatalogRowValidator.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/SafeReasonCode.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/validation/StockCatalogRowValidatorTest.java`
- [X] T051 [US2] Strengthen repeat-import and administrator-preservation tests to compare count, all persisted business fields, UUIDs, `created_at`, and `updated_at`; assert 200 `UNCHANGED` outcomes for an identical import and successful `EXISTING_RECORD_PRESERVED` evidence for modified records, including both Yahoo `.NS` and `.BO` identity-resolution paths in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/ImportSummary.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterRepeatImportIntegrationTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterPreservationIntegrationTest.java` (partial)
- [X] T052 [US1/US2/US3] Add end-to-end BSE leading-zero coverage proving values such as symbol `000123` and provider code `YAHOO:BSE:000123.BO` remain strings through parsing, normalization, persistence, identity resolution, and repeat import in `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/StockCatalogParserTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/validation/StockCatalogRowValidatorTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterInitialImportIntegrationTest.java` (partial)
- [X] T053 [US3/US4] Make malformed catalog failures produce safe failed, non-retryable ImportSummary evidence, and make unreadable source failures produce safe failed, retryable ImportSummary evidence when the failure is potentially recoverable and append-only `stock.imported` audit evidence with bounded source metadata, zero unsafe mutation, required distinct `SOURCE_UNREADABLE`/`MALFORMED_CATALOG` reasons, counts, correlation context, actor, and retryability; cover invalid JSON, missing/empty/non-array `stocks`, and unreadable sources without logging raw input, payloads, secrets, or exception details in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockCatalogParser.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/SafeReasonCode.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditEventService.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterMalformedSourceIntegrationTest.java` (partial)
- [X] T054 [US2/US3] Separate PostgreSQL uniqueness-race recovery from the failed insert transaction by using a separate Spring transaction boundary, proxy, or TransactionTemplate for the insert attempt, and performing the fresh identity/provider-code lookup only after the failed insert transaction has completed rollback, then classify the winner as a convergent preserve outcome or the failure as a safe retryable persistence outcome; add race/rollback coverage while retaining row isolation in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRepositoryAdapter.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterPersistenceFailureIntegrationTest.java` (partial)
- [X] T055 [US1-US4] Run all Market Data PostgreSQL-backed feature tests with PostgreSQL, Flyway, and `-Dpostgres.integration-tests=true` enabled, resolve failures and conditional skips across Yahoo validation, unsupported-provider rejection, NSE/BSE identity resolution, repeat/preservation and leading-zero behavior, malformed/unreadable evidence, audit records, migration constraints, and sector-search regression, then update the feature quickstart/README with the verified command and evidence while changing no public import/admin endpoint, applied migration, or unrelated service using `services/market-data-service/mvnw.cmd`, `services/market-data-service/src/test/java/com/stockastic/marketdata/`, `specs/002-stock-master-seed-reconciliation/quickstart.md`, and `services/market-data-service/README.md`. The final verification must show zero skipped PostgreSQL feature tests. If PostgreSQL is unavailable, leave T055 incomplete and report the environment blocker rather than treating skipped tests as passing verification.

## Phase 9: Convergence

**Purpose**: Close remaining conflict-accounting, concurrent provider-code reconciliation, repeat-import evidence, and configured processing-limit gaps without changing public boundaries or applied migrations.

- [X] T056 [US2/US3/US4] Correct `conflictRows` accumulation and safe audit evidence so every rejected duplicate or `IDENTITY_CONFLICT` outcome is counted consistently with `rejectedRows`, while preserved existing-record differences retain their required successful preservation evidence; add assertions for deterministic duplicate input, database identity conflict, summary counts, reason counts, and emitted `stock.imported` metadata in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/model/ImportSummary.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditEventService.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/importer/StockImportSummaryTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterMixedValidityIntegrationTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/audit/StockImportAuditRedactionTest.java` (partial)
- [X] T057 [US2/US3] Classify a post-`DataIntegrityViolationException` provider-code winner belonging to a different `(provider, exchange, symbol)` identity as `REJECTED_DUPLICATE` with `IDENTITY_CONFLICT`, while retaining `EXISTING_RECORD_PRESERVED` only when the winning row resolves to the same canonical identity; add concurrent provider-code race coverage that verifies rollback-safe lookup ordering, row isolation, conflict/rejection counts, and unchanged database state in `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRowProcessor.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockImportRepositoryAdapter.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterPersistenceFailureIntegrationTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterMixedValidityIntegrationTest.java` (partial)
- [X] T058 [US1/US2/US4] Exercise configured importer processing limits end to end, including configured batch size and row timeout/bounded-processing behavior, and strengthen repeated-import coverage to assert stable counts, UUIDs, persisted values, timestamps, `UNCHANGED` outcomes, zero conflict rows for an unchanged rerun, and safe evidence under the configured limits; implement only within the existing internal importer/job boundary and cover `services/market-data-service/src/main/java/com/stockastic/marketdata/config/MarketDataProperties.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImporter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/importer/StockMasterImportJob.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/ConfigurationPropertiesTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterRepeatImportIntegrationTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockMasterImportPerformanceTest.java` (partial)
