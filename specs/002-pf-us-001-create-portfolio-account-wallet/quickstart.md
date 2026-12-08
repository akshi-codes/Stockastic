# Quickstart Validation: PF-US-001 Create Portfolio Account and Wallet

This guide validates the PF-US-001 behavior against the approved internal contract and
Portfolio schema decisions. The contract source of truth is the existing feature contract
profile; this guide does not create a second contract file.

## Prerequisites

- Java 21 LTS and Maven dependencies available to the repository Maven wrapper.
- Repository dependencies available to Maven.
- Synthetic UUIDs only; never use real credentials or personal data.
- The approved PF-US-001 internal contract profile in `contracts/` and this feature
  directory.
- For database checks, a local PostgreSQL instance started by the repository Compose
  setup and Portfolio database-profile values supplied through environment variables.

## 1. Run the existing and feature unit suites

From the repository root:

```powershell
Push-Location services/identity-service
.\mvnw.cmd -f ..\portfolio-service\pom.xml -B test
Pop-Location
```

Expected result: unit, service, security, contract, audit, and feature tests pass;
the local scaffold remains distinguishable from the approved PF-US-001 boundary.

## 2. Validate clean migration and upgrade behavior

Start the repository PostgreSQL service using local-only credentials, then configure:

```powershell
$env:SPRING_PROFILES_ACTIVE = "database"
$env:DB_URL = "jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME = "admin"
$env:DB_PASSWORD = "<local-only-password>"
$env:OWNED_SCHEMA = "portfolio"
$env:FLYWAY_ENABLED = "true"
Push-Location services/identity-service
.\mvnw.cmd -f ..\portfolio-service\pom.xml -Dpostgres.integration-tests=true -B test
Pop-Location
```

Expected result: clean installation creates only the approved Portfolio objects;
upgrade applies the new account/wallet migration after the existing schema/audit
history; constraints and indexes enforce uniqueness and one-to-one ownership; no
cross-schema object is created; a supported backout path is documented.

## 3. Validate the approved internal operation

Call `POST /internal/v1/portfolio/account-wallet` using the contract-approved
Identity service principal, `X-Internal-Service-Token`, UUID `X-Correlation-Id`, UUID
`X-Idempotency-Key`, and a synthetic investor request. Run these scenarios:

| Scenario | Expected outcome |
|---|---|
| Valid identity with no Portfolio records | One account and one wallet, INR currency, zero available/locked balances, safe result, audit outcome |
| Repeat same operation | Same authoritative account-wallet result; no new wallet or financial effect |
| Two or more simultaneous operations | One committed pair; equivalent result or approved duplicate response |
| Unknown fields or client balance/currency override | Safe validation/malformed-request result; no mutation |
| Missing, invalid, mismatched, unauthorized, inactive, or ineligible identity | Safe authentication/authorization/eligibility result; no mutation |
| Existing account without wallet | Safe integrity conflict and operator reconciliation evidence; no automatic repair |
| Identity/database unavailable | Safe dependency/unavailable result with correlation and approved retryability |
| Mutation timeout/ambiguous response | Lookup or reconciliation before retry; no blind duplicate mutation |
| Audit write failure | No successful account-wallet result is reported without durable audit outcome |

## 4. Evidence review

Confirm that evidence maps to AC-001 through AC-005 and includes:

- unit validation/ownership/currency/zero-balance tests;
- repository and transaction rollback tests;
- clean-install and upgrade migration tests;
- concurrency and duplicate/idempotency tests;
- internal contract, authentication, authorization, correlation, and safe-error tests;
- audit, redaction, structured logging, and integrity-reconciliation tests.

## 5. Conditional frontend wallet gate

The existing `/portfolio/wallet` capability is not enabled by this story until
Portfolio publishes the approved versioned response schema, authorization behavior,
empty-result semantics, availability/freshness semantics, and safe error mapping.

Before that approval, verify that:

- no browser request targets `/internal/v1/portfolio/account-wallet`;
- no direct Portfolio service or database URL is used;
- no wallet data, identifiers, request metadata, credentials, or tokens are persisted
  in Redux or browser storage;
- no browser create, repair, or wallet mutation action exists; and
- no response fields or freshness rules are inferred from the capability name.

After Portfolio approval, run only approved Gateway fixtures for loading, success, empty,
validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded
outcomes. Verify authoritative Portfolio values, correlation-linked safe errors,
semantic and keyboard accessibility, announced status/error changes, non-color cues,
reduced motion, 320 CSS pixel support, and 200% zoom. Do not enable the route from an
incomplete or undocumented payload.

## Frontend validation run: 2026-09-18

The requested commands were attempted from `frontend/`:

| Command | Result | Limitation |
|---|---|---|
| `npm.cmd run lint` | Blocked | `eslint` is not installed or available in `frontend/node_modules`. |
| `npm.cmd test` | Blocked | `vitest` is not installed or available in `frontend/node_modules`. |
| `npm.cmd run build` | Blocked | `vite` is not installed or available in `frontend/node_modules`. |

These are environment/dependency availability failures, not assertions of feature-test
failure. Re-run after the checked-in frontend dependencies are installed. The source
scan confirms that frontend runtime code contains no `/internal/v1/portfolio/account-wallet`
request and that the existing persistence allowlist contains only session status and
preferences.
