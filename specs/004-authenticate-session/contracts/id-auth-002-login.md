# ID-AUTH-002 Login and Initial Session Contract

## Ownership and route

| Item | Contract |
|---|---|
| Owning service | Identity Service |
| Public entry point | API Gateway only |
| Method and path | `POST /api/v1/identity/auth/login` |
| Authentication | Public endpoint; credentials are verified by Identity Service |
| Versioning | Existing `/api/v1` route family |
| Cross-origin behavior | Existing Gateway CORS policy; browser credentials are permitted only for approved origins |

## Request

`Content-Type: application/json`

| Field | Type | Required | Rules |
|---|---|---|---|
| `identifier` | string | Yes | Trim before processing; must be a valid registered email address or mobile number according to Identity validation conventions. |
| `password` | string | Yes | Must be non-blank. It is never logged, returned, persisted outside existing password-hash handling, or stored by the frontend. |

Example:

```json
{
  "identifier": "investor@example.com",
  "password": "user-supplied-secret"
}
```

## Successful response

Status: `200 OK`

```json
{
  "accessToken": "short-lived-access-token",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "userId": "uuid",
    "role": "INVESTOR",
    "status": "ACTIVE"
  }
}
```

| Field | Contract |
|---|---|
| `accessToken` | Short-lived bearer access token. The browser keeps it in memory only. |
| `tokenType` | Always `Bearer`. |
| `expiresIn` | Positive lifetime in seconds. |
| `user` | Safe, non-sensitive session identity and authorization context only. |

The response also establishes the protected refresh/session cookie. It is host-only, `HttpOnly`, `SameSite=Lax`, and `Secure` outside local development. Its path is limited to the Identity authentication refresh/session endpoints. Local development may set `Secure=false` only when explicitly configured for HTTP.

## Error response contract

Errors use the existing safe API error envelope and correlation identifier conventions.

| Status | Code | When | User-safe message rule |
|---|---|---|---|
| `400` | `VALIDATION_ERROR` | Missing, blank, or malformed request values | Identify validation remediation without revealing account existence. |
| `401` | `INVALID_CREDENTIALS` | Unknown identifier, wrong password, inactive/blocked account, or otherwise ineligible account | Use one generic authentication message for every credential failure. |
| `429` | `RATE_LIMITED` | Five failed attempts for normalized identifier plus trusted client source within 15 minutes | State that sign-in is temporarily unavailable and include the retry window when safe. |
| `503` | `AUTHENTICATION_UNAVAILABLE` | Required authentication dependency cannot safely complete the request | Tell the user to try again later; do not expose dependency details. |
| `500` | Existing internal-error code | Unexpected failure | Existing generic internal-error behavior. |

The API must not return password, password-hash, credential algorithm, refresh token, session identifier, account-existence, or detailed authorization failure information.

## Gateway-to-Identity trust boundary

1. Gateway preserves the existing correlation identifier behavior.
2. Gateway removes any browser-supplied trusted-client-source marker before forwarding a login request.
3. Gateway derives the client source from trusted gateway/request context and forwards only a dedicated internal marker needed for the Identity login throttle.
4. Identity accepts that marker only when the existing Gateway-only boundary establishes that the request came through Gateway.
5. The existing generic Gateway per-IP rate limiter remains a complementary edge control; it does not replace the credential-aware Identity throttle.

## Frontend integration contract

1. The sign-in page sends only `identifier` and `password` through the existing Gateway client.
2. The request uses existing browser credential support so the protected cookie can be accepted; the application never reads or persists that cookie.
3. On success, the frontend stores only the short-lived access token and safe user claims in its existing in-memory session state.
4. On every expected failure, the frontend renders the safe message from this contract and keeps the password out of telemetry, logs, URLs, and client storage.
5. The frontend redirects to a validated requested destination when authorized; otherwise it uses the role defaults defined in the feature specification.
