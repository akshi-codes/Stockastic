# Data Model: ID-US-003 Refresh and Restore User Session

## Ownership and compatibility

Identity owns every persistent record in this feature. The frontend and Gateway do not store refresh-session state and do not read the Identity schema. The implementation adds a forward-only migration after `V4__create_identity_login_sessions.sql`; V4 must not be edited because deployed databases may already have applied it.

Existing V4 rows remain valid after migration. Each is backfilled as the root of its own refresh family by setting `family_id = session_id`. Existing hashed credentials, issue times, absolute expiry times, revocation state, and user relationships are preserved.

## Existing entity: UserAccount

`user_account` remains the authoritative account and eligibility source.

| Field | Meaning in this feature |
|---|---|
| `user_id` | UUID used as the JWT subject and refresh-session owner. |
| `role` | Supported application role, currently including `INVESTOR` and `ADMIN`. |
| `account_status` | Current lifecycle decision. `ACTIVE` is required to renew a session and restore an allowed user. |
| `kyc_status` | Investor KYC state used to derive eligibility fields; it is not interpreted for non-investor roles. |

Rules:

- Refresh requires an existing `ACTIVE` account. A missing or non-active account is returned to the browser as a generic invalid session.
- `/me` resolves the verified JWT subject to this table. A verified subject with an existing `BLOCKED`, `INACTIVE`, `DELETED`, or otherwise denied account receives `403`; a subject with no account row receives `401` because it no longer maps to a valid identity.
- Current supported credential-bearing roles are `INVESTOR`, `ADMIN`, and `REVIEWER`. Unsupported or malformed roles fail closed rather than receiving a partial current-user response.
- The service must not accept a user ID, role, account status, or KYC value supplied by the browser.

## Extended entity: RefreshSession

Table: `refresh_session`

| Field | Type | Null | Rule |
|---|---|---:|---|
| `session_id` | UUID | No | Primary key for one refresh credential record. |
| `family_id` | UUID | No | Stable identifier copied from the root to every successor. Existing rows are backfilled with their own `session_id`. |
| `user_id` | UUID | No | Foreign key to the owning Identity account. |
| `token_hash` | CHAR(64) | No | Unique lowercase SHA-256 hash of the opaque refresh credential. Raw credentials are never stored. |
| `issued_at` | TIMESTAMPTZ | No | Time this credential was created. |
| `expires_at` | TIMESTAMPTZ | No | Absolute family expiry. Every successor copies the root value; rotation never extends it. |
| `revoked_at` | TIMESTAMPTZ | Yes | Terminal invalidation time for logout, replay response, account denial, or administrative revocation. |
| `rotated_at` | TIMESTAMPTZ | Yes | Time this credential was successfully consumed and replaced. |
| `rotated_from_session_id` | UUID | Yes | Self-reference to the predecessor. Null only for a family root. Unique when present. |
| `replaced_by_session_id` | UUID | Yes | Self-reference to the one successor produced by rotation. Unique when present. |

Relationships and constraints:

- One user has many refresh families; one family has one or more session rows.
- A session has at most one predecessor and at most one successor.
- A row cannot reference itself as predecessor or successor.
- `rotated_at` and `replaced_by_session_id` are both null or both non-null.
- An active credential has `revoked_at IS NULL`, `rotated_at IS NULL`, and `expires_at > now()` using the database/server clock at evaluation time. Equality is expired.
- A family is active only while it has one unexpired, unrevoked leaf. Replay revokes every unrevoked row in that family in the same transaction.
- The existing unique token-hash constraint remains. Add indexes for `family_id`, `rotated_from_session_id`, and `replaced_by_session_id`; retain the existing user/expiry index.

### Migration sequence

1. Add lineage columns as nullable so existing rows can be transformed safely.
2. Backfill `family_id = session_id` for every V4 row.
3. Mark `family_id` non-null.
4. Add self-referencing foreign keys, uniqueness, paired-state checks, and indexes.
5. Verify both an empty schema migration and a V4-to-new-version upgrade against PostgreSQL.

### Refresh state transitions

```text
issued/active
  | successful locked rotation
  v
rotated ----------------------> successor issued/active
  | predecessor presented again             |
  +---------------- family revoke <----------+

issued/active -- expiry, logout, account denial, or admin action --> revoked/invalid
```

The valid rotation transaction locks the presented row, validates the account and session, inserts exactly one successor with the same `family_id` and `expires_at`, and marks the predecessor rotated and replaced. Replay handling locks the reused predecessor, revokes every unrevoked row in only that family, writes mandatory replay audit evidence, and returns a replay-rejection result; the controller maps that result to generic `401` only after commit. If persistence or mandatory audit work fails, the transaction rolls back and the controller returns `503`; it must not report completed revocation or issue credentials. A valid rotation rollback leaves the predecessor active when persistence, token signing, or required audit work fails.

## Derived response model: CurrentUserContext

This is a response projection, not a table.

| Field | Type | Investor | Non-investor |
|---|---|---|---|
| `userId` | UUID | Account value | Account value |
| `role` | String | Account value | Account value |
| `accountStatus` | String | Account value | Account value |
| `kycStatus` | String/null | Account value | `null` |
| `tradingEligible` | Boolean/null | Derived from current account and KYC policy | `null` |
| `reviewRequired` | Boolean/null | Derived from current KYC policy | `null` |

The complete mapping is:

| Current state | `tradingEligible` | `reviewRequired` |
|---|---:|---:|
| `INVESTOR`, account `ACTIVE`, KYC `APPROVED` | `true` | `false` |
| `INVESTOR`, KYC `PENDING` | `false` | `true` |
| `INVESTOR`, KYC `NOT_SUBMITTED` or `REJECTED` | `false` | `false` |
| `ADMIN` or `REVIEWER` | `null` | `null` |

Any unknown/null role, account state, or investor KYC state fails closed as an integration/availability error rather than yielding fabricated eligibility. Implementation must centralize this mapping and cover every supported value. Non-investor eligibility fields are explicit JSON nulls to keep one stable shape.

## Retention ownership

No exact Identity/platform retention duration is currently approved. This feature therefore introduces no automated purge, archive, export, or deletion for refresh lineage, audit evidence, or correlation records; the minimum necessary records remain append-only until a separately approved lifecycle policy defines bounded handling without weakening replay detection or audit traceability. Raw credentials and credential hashes must never be duplicated into audit records.

## Transient model: AccessCredential

The access credential and its expiry metadata exist only in the response and frontend memory. They are not persisted by Redux, browser storage, URLs, logs, or analytics. The server access JWT contains the established subject, issuer, audience, role/authority, issued time, and expiry claims. `/me` re-reads current Identity state instead of treating role/status claims as current account data.

## Transient model: RecoveryAttempt

The frontend tracks one in-memory attempt per browser context:

| Field | Purpose |
|---|---|
| `generation` | Monotonic guard; late work from an older generation cannot overwrite logout or a newer attempt. |
| `phase` | `bootstrapping`, `refreshing`, `validating`, `authenticated`, or terminal failure. |
| `refreshPromise` | Same-tab single-flight promise. |
| `replayedRequest` | Marks the eligible read as already replayed. |
| `invalidated` | Prevents a late success from restoring a deliberately cleared session. |

No part of this model survives reload.

## Transient model: CrossTabSessionMessage

Messages are same-origin, short-lived, and never written to browser storage:

| Field | Purpose |
|---|---|
| `type` | `refresh-started`, `refresh-succeeded`, `refresh-failed`, or `session-invalidated`. |
| `requestId` | Correlates waiting contexts to the leader attempt without revealing a server session ID. |
| `generation` | Allows receivers to reject stale completion messages. |
| `accessToken` | Present only on `refresh-succeeded`; accepted into memory and then verified by `/me`. |
| `occurredAt` | Bounds waiting and discards stale messages. |

Refresh credentials, cookie values, token hashes, passwords, and server session identifiers are forbidden in these messages.
