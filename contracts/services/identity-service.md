# Identity Service Contract

Status: Approved  
Version: v1  
Owner: Identity Service  
Owned schema: `identity`

## Ownership

Identity owns users, credentials, refresh sessions, account status, roles, profile data, profile images, KYC submissions, KYC review decisions, reviewer audit facts, and trading eligibility derived from identity/KYC/account state.

Identity must not own wallet, bank ledger, order, holding, market quote, notification inbox, or AI conversation records.

## Public REST Endpoints

| ID | Method | Endpoint | Access | Success | Idempotency |
| --- | --- | --- | --- | --- | --- |
| ID-AUTH-001 | POST | `/api/v1/identity/auth/register` | Public, rate limited | `201` | Natural uniqueness by email/mobile plus consent version |
| ID-AUTH-001-POLICY | GET | `/api/v1/identity/auth/registration-policy` | Public | `200` | Read-only current consent versions |
| ID-AUTH-001-STATUS | GET | `/api/v1/identity/auth/registration-status` | Public | `200` | Read-only normalized identity recovery lookup |
| ID-AUTH-002 | POST | `/api/v1/identity/auth/login` | Public, rate limited | `200` | Not required |
| ID-AUTH-003 | POST | `/api/v1/identity/auth/refresh` | Protected refresh cookie | `200` | Strict one-time rotation; family expiry never extends |
| ID-AUTH-004 | POST | `/api/v1/identity/auth/logout` | Current session | `204` | Repeat logout is safe |
| ID-ME-001 | GET | `/api/v1/identity/me` | `INVESTOR`, `ADMIN`, or `REVIEWER` bearer | `200` | Read-only; authoritative account re-read |
| ID-ME-001-INTERNAL | GET | `/internal/v1/identity/users/{userId}/eligibility` | Authenticated internal service (`trading-service`) | `200` | Read-only |
| ID-PROF-001 | GET | `/api/v1/identity/profile` | Authenticated owner | `200` | Read-only |
| ID-PROF-002 | PUT | `/api/v1/identity/profile` | Authenticated owner | `200` | Not required unless story adds replay-sensitive behavior |
| ID-PROF-003 | POST | `/api/v1/identity/profile/image` | Authenticated owner | `200` | Replace is last-write-wins with audit |
| ID-PROF-004 | POST | `/api/v1/identity/profile/password` | Authenticated owner | `204` | Not required; re-auth/current password required |
| ID-PROF-005 | POST | `/api/v1/identity/account/deletion-requests` | Authenticated owner | `202` | Request state prevents duplicate open request |
| ID-KYC-001 | POST | `/api/v1/identity/kyc/pan/verify` | Authenticated owner | `200` | Workflow-state idempotent |
| ID-KYC-002 | GET | `/api/v1/identity/kyc/personal-details` | Authenticated owner | `200` | Read-only |
| ID-KYC-003 | GET | `/api/v1/identity/kyc/application-review` | Authenticated owner | `200` | Read-only |
| ID-KYC-004 | POST | `/api/v1/identity/kyc/application/submit` | Authenticated owner | `202` | Workflow-state idempotent |
| ADM-KYC-001 | GET | `/api/v1/admin/kyc/submissions` | Admin/Reviewer | `200` | Read-only |
| ADM-KYC-002 | GET | `/api/v1/admin/kyc/submissions/{kycSubmissionId}` | Admin/Reviewer | `200` | Read-only |
| ADM-KYC-003 | POST | `/api/v1/admin/kyc/submissions/{kycSubmissionId}/approve` | Approval permission | `200` | State transition allowed only once from `PENDING_REVIEW` |
| ADM-KYC-004 | POST | `/api/v1/admin/kyc/submissions/{kycSubmissionId}/reject` | Rejection permission | `200` | State transition allowed only once from `PENDING_REVIEW` |

### Internal Current-User Eligibility Read

`GET /internal/v1/identity/users/{userId}/eligibility` is the approved
Identity-to-Trading internal read route for the current eligibility decision.
It is restricted to authenticated allow-listed service callers and uses the
approved internal service-authentication contract. The response shape is the
approved Current User / Eligibility Response below, with fields `userId`,
`role`, `accountStatus`, `kycStatus`, `tradingEligible`, and `reviewRequired`.
The approved eligibility values are `role=INVESTOR`; `accountStatus=ACTIVE`
required, with `BLOCKED`, `DELETED`, `INACTIVE`, or `PENDING` rejected;
`kycStatus` of `NOT_SUBMITTED`, `PENDING`, `APPROVED`, `REJECTED`, or
workflow-only `PENDING_REVIEW`, with only `APPROVED` accepted; boolean
`tradingEligible`, which must be true; and boolean `reviewRequired`, which is
non-authoritative. The approved read behavior preserves `X-Correlation-Id`,
uses configured connect/read timeouts, permits at most one retry for retryable
transport failures, and does not retry business rejection or malformed
contracts. Missing, contradictory, stale, malformed, or unavailable results,
and producer `5xx`, map to retryable dependency-unavailable handling; known
business `4xx` results remain safe business outcomes. Internal authentication
failures are integration failures, never investor eligibility rejections, and
no `409` is emitted unless an owning contract defines it.

## Required DTOs

### Register Request

```json
{
  "email": "investor@example.com",
  "mobile": "+919876543210",
  "password": "<password>",
  "fullName": "Asha Rao",
  "consents": [
    { "consentType": "TERMS_OF_SERVICE", "documentVersion": "2026-08" },
    { "consentType": "PRIVACY_NOTICE", "documentVersion": "2026-08" }
  ]
}
```

### Register Response

The browser reads the current consent versions from
`GET /api/v1/identity/auth/registration-policy` before submitting. The response
contains only `termsOfServiceVersion` and `privacyNoticeVersion`.

After an uncertain or unavailable registration result, the browser calls
`GET /api/v1/identity/auth/registration-status?email=...&mobile=...`. It returns
only `ALREADY_REGISTERED` or `NOT_REGISTERED`; it never returns account details,
credentials, or existence information for a different normalized identity.

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "NOT_SUBMITTED"
}
```

Registration returns `201 Created` with this safe receipt only. It never returns
password material, access/refresh tokens, or raw consent payloads. Duplicate
normalized email/mobile values return `409 DUPLICATE_REGISTRATION`; invalid
input or consent returns the standard `400 VALIDATION_ERROR` envelope.

### Login Request and Response

```json
{ "identifier": "investor@example.com", "password": "<password>" }
```

```json
{
  "accessToken": "<short-lived-token>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { "userId": "uuid", "role": "INVESTOR", "status": "ACTIVE" }
}
```

### Refresh and Current User

`POST /api/v1/identity/auth/refresh` accepts no request body and reads only the
configured host-only `HttpOnly`, `Secure`, `SameSite=Lax` refresh cookie scoped
to `/api/v1/identity/auth`. A successful response uses the login response shape,
sets one replacement cookie, and includes `Cache-Control: no-store`. Rotation
locks the presented row, creates one successor, links the predecessor, and
preserves the family's original absolute expiry. Reuse of a rotated predecessor
revokes only that refresh family and commits mandatory replay audit evidence
before the controller returns generic `401 SESSION_INVALID`. Persistence,
signing, or mandatory-audit uncertainty rolls the transaction back and returns
`503 AUTHENTICATION_UNAVAILABLE`; `400 INVALID_REQUEST`, `403 FORBIDDEN`, and
Gateway-owned `429 RATE_LIMITED` retain their standard meanings.

`GET /api/v1/identity/me` validates the bearer signature, issuer, audience, and
expiry before reading the verified subject's current Identity account. Its
stable response always contains `userId`, `role`, `accountStatus`, `kycStatus`,
`tradingEligible`, and `reviewRequired`. `INVESTOR` uses the current KYC matrix:
`APPROVED` enables trading, `PENDING` requires review, and `NOT_SUBMITTED` or
`REJECTED` sets both booleans false. `ADMIN` and `REVIEWER` receive JSON null for
all investor-only fields. A missing subject row is `401 UNAUTHORIZED`; an
existing blocked, inactive, or deleted account is `403 FORBIDDEN`; unsupported
identity state or an unavailable dependency is `503 AUTHENTICATION_UNAVAILABLE`.
The endpoint is read-only, no-store, and never emits `Set-Cookie`.

Session observability uses only bounded labels. Refresh increments
`identity.session.refresh` with `outcome=success|rejected|replay|failure` and
the approved bounded reason set. Current-user reads increment
`identity.current_user.read` with `outcome=success|unauthorized|forbidden|failure`
and its approved bounded reasons. Audit actions are versioned and redacted;
credentials, hashes, identifiers, correlation values, paths, exception text,
and other unbounded values never become metric labels. Refresh lineage and
audit/correlation records remain append-only with no automated purge, archive,
export, or deletion until a separately approved lifecycle policy exists.

### Current User / Eligibility Response

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "APPROVED",
  "tradingEligible": true,
  "reviewRequired": false
}
```

### KYC Verification Request and Response

```json
{ "panNumber": "ABCDE1234F", "dateOfBirth": "1998-06-12" }
```

```json
{
  "kycSubmissionId": "uuid",
  "panVerificationStatus": "VERIFIED",
  "fullName": "Rahul Sharma",
  "nextStep": "PERSONAL_DETAILS"
}
```

## State and Validation Contract

| Area | Rules |
| --- | --- |
| Account status | Blocked, deleted, inactive, or pending users cannot authenticate, refresh, or initiate investor transactions. |
| KYC states | `NOT_SUBMITTED`, `PENDING`, `APPROVED`, `REJECTED`; admin review uses `PENDING_REVIEW` for decision workflow where needed. |
| KYC decisions | Approve/reject only from `PENDING_REVIEW`; write review, audit fact, and submission transition atomically. |
| Rejection codes | `INFORMATION_MISMATCH`, `IDENTITY_VERIFICATION_FAILED`, `FACE_VERIFICATION_FAILED`, `ESIGN_VERIFICATION_FAILED`, `DOCUMENT_VERIFICATION_FAILED`, `OTHER`. |
| Sensitive data | Full PAN, Aadhaar, bank account, face data, OTP, e-sign payloads, password material, refresh token values, and KYC documents are never returned in ordinary responses. |

## Cross-Service Dependencies

| Direction | Contract |
| --- | --- |
| Identity -> Portfolio | KYC onboarding may use Portfolio bank resources through canonical bank-account APIs or approved internal workflow. |
| Trading/Portfolio/Notification/AI -> Identity | Read current subject, role, account status, and KYC/trading eligibility through token validation or approved internal read. |
| Identity -> Notification | Emit safe KYC/account notification events through producer-owned outbox. |

## Events

| Event Type | Producer | Consumer | Payload Minimum |
| --- | --- | --- | --- |
| `identity.kyc.submitted` | Identity | Notification | `userId`, `kycSubmissionId`, `submittedAtUtc`, safe status text |
| `identity.kyc.approved` | Identity | Notification | `userId`, `kycSubmissionId`, `reviewedAtUtc` |
| `identity.kyc.rejected` | Identity | Notification | `userId`, `kycSubmissionId`, `reasonCode`, `reviewedAtUtc` |
| `identity.account.status-changed` | Identity | Notification | `userId`, `previousStatus`, `newStatus`, `changedAtUtc` |

## Verification

- Password hashing and no password/refresh-token response tests.
- Duplicate registration and invalid-login non-disclosure tests.
- Account-status authentication denial tests.
- KYC transition, retry, and admin concurrency tests.
- Cross-user profile/KYC access denial tests.
- Contract tests for `/identity/me`, auth, profile, KYC, and admin KYC DTOs.
- Refresh rotation/replay concurrency, rollback, cookie, no-store, bounded-metric, and redacted-audit tests.
- Current-user role/KYC matrix, issuer/audience/expiry, missing/denied account, and no-mutation tests.
