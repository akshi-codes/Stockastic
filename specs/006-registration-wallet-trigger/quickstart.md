# Validation and recovery

Run Identity and Portfolio with their `database` profiles and Eureka registration. Portfolio must trust Identity's existing internal issuer, audience and JWKS and allow `identity-service`. Identity signs its own service identity; no browser/user token or shared token string is used.

Use Eureka service ID `portfolio-service` by default. Set `PORTFOLIO_BASE_URL` only when an explicit reachable HTTP(S) service origin is needed (for example `http://localhost:8084`; verify your Portfolio port). Connect/read timeouts default to 2/3 seconds. Registration waits only for the bounded immediate attempt, then returns its normal receipt even if provisioning needs recovery.

## Verify

1. Run `mvn.cmd -f services/identity-service/pom.xml test` and the focused frontend registration tests/build.
2. Register a new synthetic investor through Gateway. Expect 201, one Identity intent and a Portfolio request after account commit. Expect one Portfolio account/wallet with INR zero balances and HEALTHY status. Browser replaces registration with `/market/discovery`.
3. Login, reload or revisit market discovery: no new wallet command. Duplicate registration remains 409.
4. With Portfolio unavailable, registration remains 201; the intent becomes `RECONCILIATION_REQUIRED` with a safe reason. No automatic POST replay occurs.
5. Never-attempted pending intents are recovered by the sweep. In-flight rows older than one minute become reconciliation-required. Two instances must claim at most one pending row.

## Recovery and rollback

Operators inspect `identity.wallet_provisioning` for `RECONCILIATION_REQUIRED`, correlate with Portfolio evidence, and determine the authoritative outcome before approving an explicit recovery call using the same saved idempotency key and user ID. Follow Portfolio's approved create/retrieve procedure; do not repair its tables or reset intent state blindly. No recovery HTTP endpoint or automatic backfill is added.

V6 is forward-only. Keep delivery evidence when rolling code back; do not delete wallets, intents, audit history or Flyway history. Roll back the application release and stop the provisioning worker, then reconcile unresolved intents before redeploying. Shared tracker/MR review remains a delivery step outside this local implementation request.

## Results

Verified on 2026-09-28:

- Identity suite plus corrected targeted rerun: 88 tests accounted for, 80 passed, 8 unrelated opt-in PostgreSQL tests skipped, zero remaining failures/errors. The full run initially had three setup errors in the new registration integration class; after making logging explicit and using current consent versions, `RegistrationWalletPostgresTest` passed all three tests in its targeted rerun.
- Six new PostgreSQL tests ran against the dedicated `stockastic_wallet_trigger_test` database: actual registration commit visibility, complete rollback, account preservation on Portfolio failure, unique enqueue/concurrent claim, pending restart recovery and interrupted-attempt reconciliation. Flyway applied V1 through V6 successfully. That temporary database was removed after tests; the development database was not changed.
- HTTP contract tests verified RS256 signature and service claims, exact request fields and UUID headers, CREATED/RETRIEVED outcomes, malformed responses, authorization/conflict failures, unavailable discovery and transport ambiguity without automatic replay.
- All 11 focused frontend tests passed (registration integration, recovery, submit-handler navigation, accessibility and responsive checks). `npm.cmd run lint` and `npm.cmd run build` passed. Vite reports its existing large-bundle advisory.
- `git diff --check` passed.
- Final convergence checked all seven functional requirements, three success criteria, five design decisions and six constitution principles. No remaining implementation gaps were identified. The Spec Kit prerequisite script was inaccessible on this Windows host; equivalent artifact, checklist and hook checks were performed directly.

The registration integration tests use actual PostgreSQL and a mocked Portfolio client. Separate HTTP tests verify the real client serialization/authentication contract. A live Gateway-to-Identity-to-Portfolio browser registration was not run; restart Identity on this branch to apply V6 and verify that live flow with Portfolio available before deployment.

To reproduce the database tests, create a dedicated PostgreSQL database and supply `WALLET_TEST_DB_URL`, `WALLET_TEST_DB_USERNAME` and `WALLET_TEST_DB_PASSWORD` securely. Then run `mvn.cmd -f services/identity-service/pom.xml test -Dwallet.postgres.tests=true`. Do not point these tests at the shared development database.
