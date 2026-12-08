# Contract: ID-AUTH-003 Session Refresh and Current User

## Scope and ownership

Identity owns both contracts. Browsers call them only through the API Gateway under `/api/v1`; direct service access is not a supported client contract. Existing login, JWT issuer/audience, correlation, shared error-envelope, and Gateway-only policies remain in force.

## POST `/api/v1/identity/auth/refresh`

Rotates the protected refresh credential and issues a replacement access credential. The endpoint is publicly routed only because the cookie is the authentication credential; it is not an anonymous session-creation route.

### Request

- Method: `POST`
- Body: none
- Cookie: configured refresh cookie, currently `stockastic_refresh`
- Browser origin: `Origin`, or trusted `Referer` fallback when applicable, must match a configured browser origin.
- Correlation: preserve or establish the existing correlation ID through Gateway and Identity.
- The cookie remains host-only, `HttpOnly`, `Secure`, `SameSite=Lax`, and scoped to `/api/v1/identity/auth`. Only documented localhost development configuration may disable `Secure`.

### Success: `200 OK`

```json
{
  "accessToken": "<short-lived JWT>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "userId": "ca2a94cb-5089-4ac5-ad3c-bc98eb073c64",
    "role": "INVESTOR",
    "status": "ACTIVE"
  }
}
```

- The JSON shape stays compatible with the established login response.
- `Set-Cookie` replaces the presented credential only after the rotation transaction succeeds.
- The successor keeps the family’s original absolute `expires_at`.
- Include `Cache-Control: no-store` and the established anti-caching headers.
- Never include the refresh credential or its hash in JSON, headers other than `Set-Cookie`, logs, audit payloads, or metrics labels.

### Failure behavior

Failures use the existing `ApiErrorResponse` fields: `code`, `message`, `timestamp`, `path`, `correlationId`, `fieldErrors`, and `retryable`.

| Status | Code | Stable meaning | Browser action |
|---|---|---|---|
| `400` | `INVALID_REQUEST` | Request structure is invalid, including a body where none is supported. | Do not retry automatically. |
| `401` | `SESSION_INVALID` | Refresh credential is missing or unsent, malformed, unknown, expired, revoked, already rotated, or belongs to an account no longer eligible to renew. | Expire the configured cookie where a response can safely do so, clear local session, require sign-in. |
| `403` | `FORBIDDEN` | Trusted-origin/Gateway-only security policy denies the request. | Do not retry or refresh. |
| `429` | `RATE_LIMITED` | Edge/session abuse protection limits the request. | Do not retry automatically as session recovery. |
| `503` | `AUTHENTICATION_UNAVAILABLE` | Required signing, persistence, audit, or Identity dependency is unavailable. | Treat the outcome as ambiguous and require sign-in; do not replay the old credential. |

All invalid credential conditions share one non-enumerating `401` code and message. Replay detection detail is operational only. A replayed predecessor revokes its active family and writes mandatory replay audit evidence in one transaction. The transactional service returns a replay-rejection result; only after that transaction commits does the controller map the result to generic `401`. If revocation or mandatory audit persistence fails, the transaction rolls back and the response is `503`, never `401` or success. A concurrent second request must not create a sibling successor.

The server clock is authoritative. A row is refreshable only while `now < expiresAt`; equality is expired. Family revocation is limited to the family containing the reused credential and does not invalidate unrelated device/session families. Numeric throttling remains owned by the approved Gateway authentication policy; this contract only requires safe `429` handling.

## GET `/api/v1/identity/me`

Returns current authoritative Identity account context for an already authenticated access token. It neither rotates nor extends a session.

### Request

- Method: `GET`
- Header: `Authorization: Bearer <access JWT>`
- Cookie: not required and not consulted
- Body: none

Spring Security must validate signature, issuer, audience, and expiry before controller logic. The service obtains `userId` from the verified subject and re-reads the Identity account; browser-supplied identity or token status claims are not authoritative.

### Success: `200 OK`

Investor example:

```json
{
  "userId": "ca2a94cb-5089-4ac5-ad3c-bc98eb073c64",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "APPROVED",
  "tradingEligible": true,
  "reviewRequired": false
}
```

Non-investor example:

```json
{
  "userId": "b5170979-1462-463a-ac08-a5c93087d2c2",
  "role": "ADMIN",
  "accountStatus": "ACTIVE",
  "kycStatus": null,
  "tradingEligible": null,
  "reviewRequired": null
}
```

Rules:

- Keep all six fields present for the supported credential-bearing roles `INVESTOR`, `ADMIN`, and `REVIEWER`.
- Investor eligibility is derived from current account/KYC policy, not copied from client state.
- `APPROVED` yields `tradingEligible=true`; `PENDING` yields `reviewRequired=true`; `NOT_SUBMITTED` and `REJECTED` yield both false. All investor eligibility requires an `ACTIVE` account.
- `ADMIN` and `REVIEWER` receive JSON null for all investor-only fields.
- Unknown/null role, account state, or investor KYC value fails closed as an integration/availability failure.
- Include `Cache-Control: no-store` and do not emit `Set-Cookie`.

### Failure behavior

| Status | Code | Stable meaning | Frontend recovery |
|---|---|---|---|
| `401` | `UNAUTHORIZED` | Bearer token is absent, invalid, expired, or its verified subject has no corresponding account row. | One coordinated refresh may be attempted for this safe read. |
| `403` | `FORBIDDEN` | Bearer is verified and its existing account has `accountStatus=BLOCKED`, `accountStatus=INACTIVE`, `accountStatus=DELETED`, or is otherwise denied by current policy. | No refresh; show the established denied/revoked state. |
| `503` | `AUTHENTICATION_UNAVAILABLE` | Current Identity state cannot be read reliably. | No refresh; show the established unavailable state. |

The current security configuration must allow `INVESTOR`, `ADMIN`, and `REVIEWER` to reach `/me` while preserving stricter authorization on unrelated Identity APIs.

## Atomicity, audit, and observability

- Lock the presented refresh row for update in the same transaction that validates state, inserts the successor, links the predecessor, and records mandatory success audit evidence.
- On replay, revoke the affected family and write mandatory replay audit evidence in one transaction, return a replay-rejection result, and map it to generic `401` only after commit. If signing, persistence, or required audit work fails, roll back the applicable rotation or revocation and return `503`; do not report success or completed replay revocation.
- Record versioned redacted audit actions for refresh success, rejection, replay/family revocation, technical failure, `/me` success, and `/me` denial.
- Increment `identity.session.refresh` with only `outcome=success|rejected|replay|failure` and `reason=none|missing|invalid|expired|revoked|reused|ineligible|origin_denied|rate_limited|signing|persistence|audit|dependency`.
- Increment `identity.current_user.read` with only `outcome=success|unauthorized|forbidden|failure` and `reason=none|invalid_token|missing_account|account_denied|unsupported_identity|dependency`.
- Metric labels MUST NOT contain user/session IDs, correlation values, credential/token material, exception messages, paths, or other unbounded text.
- Audit uses the approved versioned envelope with actor, action, target, timestamp, outcome, correlation, service, and schema version. Logs may contain only safe user/session UUIDs, reason codes, result, and correlation ID. Neither may contain raw credentials, cookie values, Authorization values, password material, or token hashes.
- No exact Identity/platform retention duration is currently approved. This feature adds no automated purge, archive, export, or deletion; minimum necessary refresh lineage and audit/correlation records remain append-only until a separately approved lifecycle policy defines bounded handling without weakening replay detection or traceability.

## Compatibility

- No existing registration or login request/response contract changes.
- No new route prefix or direct Identity browser URL.
- No new frontend or service dependency.
- Existing V4 refresh rows remain usable after the forward migration and become one-row families.
