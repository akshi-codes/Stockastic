# Frontend Security Review

**Scope:** FE-SPEC-001 frontend boundary and review evidence. This record does not
approve service-side authentication or authorization implementation.

## Controls reviewed

| Control | Required behavior | Evidence / owner |
|---|---|---|
| Session credentials | HttpOnly, Secure, SameSite session and refresh cookies; no token fields in Redux or browser storage | `gatewayClient.js` uses `withCredentials`; Identity/Gateway Security owns cookie attributes |
| Gateway boundary | All public HTTP/display-stream requests use approved `/api/v1/{domain}` paths | Capability contract, adapter scan, and `safetyEvidence.test.js`; Frontend/Platform owns client enforcement |
| Redaction | Safe categories and messages remove tokens, credentials, bank/KYC values, stack traces, and internal details | `errorHandling.js`, redaction helper, `safetyEvidence.test.js`; Frontend owner |
| Persistence | Only non-sensitive `session.status` and `preferences` survive reload | `store.js`, `stateBoundaries.test.js`; Frontend owner |
| Session invalidation | Sign-out, expiry, revocation, and rejected refresh clear protected access/private in-memory data | `SessionBootstrap.jsx`, session integration tests; Identity/Gateway Security supplies lifecycle responses |
| Cross-tab privacy | Other tabs re-bootstrap after invalidation and do not continue presenting private data | `routeAndSession.test.js`; Frontend owner with Identity/Gateway input |
| Mutation safety | Pending financial/identity mutation cannot be duplicated or automatically replayed after recovery | Trading state model and `mutationSafety.test.js`; Trading service owns idempotency/authoritative result |
| Diagnostics | Correlation IDs are retained for support while sensitive values remain redacted | Gateway client/error normalization and safety evidence; Frontend owner |

## Review limitations and follow-ups

- Cookie flags and refresh-token behavior require a deployed Gateway/Identity Security
  acceptance run; the frontend cannot verify server-set attributes in this repository.
- Production CSP, dependency scanning, TLS policy, rate limiting, and server-side
  authorization remain service/platform release gates.
- Acceptance must use deterministic non-production fixtures only. No real credentials,
  KYC documents, bank details, or financial records may appear in screenshots,
  URLs, browser storage, or logs.

**Owners:** Frontend/Platform Architecture Review for client boundary and compatibility;
Identity/Gateway Security for cookies/session; Trading and Portfolio service owners for
authoritative mutation and audit evidence.

