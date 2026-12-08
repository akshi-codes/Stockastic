# Audit Boundary

## Frontend responsibility

The frontend creates no audit records and does not own audit schemas, retention, event
ordering, authorization decisions, or compliance evidence. It only presents service
outcomes and carries safe correlation context through the approved Gateway boundary.

## Required service-owner evidence

| Owner | Required evidence | Frontend verification |
|---|---|---|
| Identity / Gateway Security | Authentication, sign-in/out, expiry, refresh rejection, revocation, authorization, and cookie-session audit events | Route/session outcomes, safe recovery, no sensitive values, correlation ID retained |
| Trading | Order submission, confirmation, duplicate prevention/idempotency, execution/authoritative outcome, and failure audit events | Review/confirmation, pending guard, no automatic replay, authoritative result, redacted diagnostics |
| Portfolio | Wallet/holding mutation or ledger audit events and authoritative balance/outcome evidence | Protected access, zero/stale/unavailable labeling, privacy clearing, correlation-safe failure |
| Market Data | Provider/display-stream availability and freshness evidence where operationally required | Freshness labels, delayed/stale/unavailable meaning, no claim that display data is trade-eligible |

## Evidence requirements

Service owners must provide:

- event name, owner, correlation ID, UTC timestamp, outcome, and relevant contract version;
- authorization decision and actor/session reference without exposing credentials or private
  payloads in frontend evidence;
- redaction-safe request/result identifiers and the authoritative service outcome;
- duplicate/retry/recovery behavior for financial or irreversible mutations;
- retention, access, and follow-up owner under the service's audit policy.

The frontend evidence bundle may show correlation IDs and safe outcome/status values, but
must redact tokens, cookies, KYC documents, bank details, account numbers, stack traces,
internal URLs, and unapproved personal or financial payloads. The frontend never treats a
client-rendered success state as an audit record or authoritative business decision.

**Approval:** Identity/Gateway Security, Trading service owner, Portfolio service owner,
and Frontend/Platform Architecture Review approve the applicable service evidence.

