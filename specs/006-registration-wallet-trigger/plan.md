# Implementation plan

Use the existing Java 21 / Spring Boot 4 / PostgreSQL Identity service and React 18 / Vite frontend. Add no dependencies. Preserve the existing `201 RegistrationResponse` and Portfolio v1 contracts.

## Design and data model

Add forward migration V6 for `identity.wallet_provisioning`, keyed by user ID, with unique idempotency key, correlation ID, state, safe reason and timestamps. State transitions are `PENDING -> IN_FLIGHT -> SUCCEEDED | RECONCILIATION_REQUIRED`. There is no automatic transition out of a terminal state. Store no financial data or credentials. Existing users are not backfilled by this change.

`WalletProvisioningStore` inserts the intent in the registration transaction and claims/finishes in separate transactions. An application event registers an AFTER_COMMIT listener. `WalletProvisioningDispatcher` sends immediately, and a small bounded scheduled sweep delivers pending rows and marks stale in-flight rows for reconciliation. Claim commits before HTTP; no database lock is held over a network call. Atomic state updates prevent two dispatchers from claiming the same row. Crash between send and completion cannot cause an automatic duplicate request.

`PortfolioWalletClient` resolves `portfolio-service` through existing DiscoveryClient, or uses an explicitly configured base URL. Use a bounded HTTP client with redirects disabled. Sign a short-lived RS256 internal token using Identity's existing encoder/key and internal issuer/audience settings. Fixed claims: subject/service_name `identity-service`, token_type `service`, scope `internal`. Send the saved key and correlation. Validate the safe response; catch errors without logging their messages or payloads.

`RegistrationScreen` clears its sensitive draft and replaces history with `/market/discovery` after successful submit. Remove all receipt-only imports/state/markup. Keep existing uncertain-registration recovery behavior.

Before dispatch (including after restart), re-read the Identity-owned user role/status. Missing or no-longer-active investors are recorded as `INELIGIBLE` for reconciliation without sending Portfolio a stale ACTIVE claim.

## Constitution check and analysis

- I: This scoped specification, clarification, plan, checklist and task list precede code; user authorization covers this integration and navigation change.
- II: Identity owns only delivery state; Portfolio retains all wallet/account tables and financial rules.
- III: Gateway remains the browser boundary; only backend Identity signs the service token.
- IV: Durable producer intent and Portfolio's existing idempotency/uniqueness cover duplicate and restart behavior. Ambiguous mutations require reconciliation; zero automatic POST retries.
- V: Existing v1 schemas remain unchanged; add safe delivery state/logs/metrics and append-only provisioning lifecycle audit through Identity's existing AuditEventService in each state-change transaction. Retain registration/Portfolio audits.
- VI: Test registration, transaction boundaries, client contract, dispatcher recovery and frontend navigation; document runtime limitations.

Pre-implementation consistency review: FR-001..007 map to T001..005 without unresolved contract changes. `/market/discovery` is public. No login or refresh hook is added. No new Gateway endpoint, dependency or cross-schema access. Complexity exceptions: none.

## Workflow execution

Specify, clarify, plan, checklist, tasks and analysis are recorded in this package for the existing chore branch. The Spec Kit prerequisite PowerShell script cannot be read on this Windows host (access denied also on elevated read); prerequisites and hook configuration are checked manually. No before/after implement or converge hooks are configured. Final convergence will compare this package to code and validation evidence.
