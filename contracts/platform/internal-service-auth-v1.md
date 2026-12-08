# Internal Service Authentication Contract v1

Status: Implemented for the active Sprint 1 platform services

This contract applies to Identity, Market Data, Trading, and Portfolio. Notification
and Market AI are future-cycle services and are intentionally excluded.

## Boundary

- Browser traffic uses the API Gateway and end-user bearer authentication.
- Service-to-service HTTP uses `/internal/v1/**` and the `X-Internal-Service-Token`
  header.
- A Gateway proof (`X-Gateway-Request`) is an edge/bypass control for public
  `/api/v1/**` traffic. It is not an internal service identity.
- Browsers and the public Gateway cannot reach `/internal/v1/**` routes.
- Services independently authenticate internal requests at their own boundary.

## Token issuance

Identity issues short-lived service tokens at:

`POST /internal/v1/identity/token`

The caller authenticates with HTTP Basic credentials. The client ID must be a
configured service identity and the secret must be injected through the runtime
environment. The endpoint is not exposed by the API Gateway.

The response uses the standard token shape:

```json
{
  "access_token": "<short-lived-service-token>",
  "token_type": "Bearer",
  "expires_in": 60
}
```

## Token validation

Every active domain service validates the token signature, issuer, audience, and
standard time claims using the Identity JWK set. A token is accepted for an
internal route only when it also contains:

```json
{
  "token_type": "service",
  "service_name": "trading-service",
  "sub": "trading-service",
  "scope": "internal"
}
```

The receiver checks `service_name` against its explicit `allowed-callers`
configuration and establishes:

- `SERVICE_IDENTITY`
- `SERVICE_CALLER_<SERVICE_NAME>`

Identity also includes a `permissions` array in service tokens. The issuer grants
only operation permissions approved for the authenticated client ID. The current
grant is `portfolio.reservations.funds.reserve` for `trading-service`, used by
Portfolio's PF-US-002 fund reservation boundary. Tokens for `api-gateway`,
`market-data-service`, and `portfolio-service` carry an empty array because their
currently approved calls use receiver-side caller checks without a named operation
permission. Identity's own account-wallet provisioning token separately carries
`portfolio.account-wallet.provision`. Receivers may map signed permission values to
authorities, but must still validate service identity and their own caller allowlist.

End-user roles are never created by an internal service token. A user token is
never accepted as a service token merely because it has a role or scope.

## Configuration

All active services use the same property group and environment names:

| Environment variable | Purpose |
|---|---|
| `INTERNAL_AUTH_ENABLED` | Enables internal service authentication |
| `INTERNAL_AUTH_HEADER` | Must be `X-Internal-Service-Token` |
| `INTERNAL_AUTH_ISSUER_URI` | Trusted Identity token issuer |
| `INTERNAL_AUTH_JWK_SET_URI` | Trusted Identity public JWK endpoint |
| `INTERNAL_AUTH_AUDIENCE` | Expected audience, normally `stockastic` |
| `INTERNAL_AUTH_TOKEN_TTL` | Issued token lifetime |
| `INTERNAL_AUTH_ALLOWED_CALLERS` | Comma-separated caller service IDs |
| `INTERNAL_CLIENT_ID` | Caller identity for a future internal client |
| `INTERNAL_CLIENT_SECRET` | Runtime-only caller credential |

Identity additionally accepts `INTERNAL_CLIENT_SECRET_*` values for the service
clients it issues tokens to. No secret is committed to this repository.

## Authorization and failures

- Missing, malformed, unsigned, expired, wrong-issuer, wrong-audience, wrong-type,
  or disallowed-caller tokens cannot satisfy `SERVICE_IDENTITY`.
- Internal endpoints require `SERVICE_IDENTITY`; user roles and Gateway markers
  do not substitute for it.
- Authentication failures use `401`; authenticated callers without the required
  service permission use `403`.
- Token values, Basic credentials, and authorization headers are excluded from
  logs, errors, metrics, and audit payloads.

## Current wiring boundary

The current repository is still a scaffold and does not yet contain the approved
Trading-to-Portfolio or Portfolio-to-Market-Data business endpoints. This change
provides the common issuance and validation foundation without inventing business
routes or cross-service database access. When those endpoints are introduced,
their clients must use this contract and the existing `/internal/v1` contracts.
