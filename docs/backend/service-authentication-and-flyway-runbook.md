# Service Authentication and Flyway Runbook

This runbook records the resolution of the Trading order-placement failure and is the baseline checklist for the remaining database-backed services.

The incident had two independent causes:

1. Trading started with user JWT validation disabled, so an otherwise valid Identity access token could not establish an authenticated principal.
2. The JPA entity for `trading.trade_order` existed, but its service-owned Flyway migration did not. Authentication then passed, but PostgreSQL rejected the first repository query because the table was absent.

## Request path and responsibility

```text
Browser/Postman
  -> API Gateway: validates the user Bearer JWT and routes /api/v1/**
  -> Owning service: validates the same user Bearer JWT independently
  -> Service-owned PostgreSQL schema: persists only through its own Flyway migrations
```

Identity owns issuing the access token and publishing its JWK set. The API Gateway owns the public route and edge authentication. Each destination service independently validates the user token; it must not trust browser-supplied identity headers or depend solely on the Gateway validation.

Internal service-to-service authentication is separate from a user request. It uses the signed `X-Internal-Service-Token` only on `/internal/v1/**` routes. Do not replace the external user's `Authorization: Bearer ...` token with an internal service token for public APIs.

## Canonical user JWT contract

Identity user tokens used by Gateway and services must agree on these claims:

| Claim | Example/value | Why it matters |
| --- | --- | --- |
| `iss` | the configured public Gateway issuer URL | Must exactly match every validator's issuer setting. |
| `aud` | `stockastic` | Must be accepted by every validator. |
| `sub` | user UUID | Identifies the authenticated user. |
| `role` / `roles` | `INVESTOR` | Grants role-based permissions. |
| `scope` | `user` | Grants scope-based permissions. |
| `iat` / `exp` | issued/expiry times | Expired tokens must return `401`. |

Authority conversion should normalize claim values to uppercase. For example, Identity's `scope: "user"` must become `SCOPE_USER`, not `SCOPE_user`. This is important for services that authorize with `hasAuthority("SCOPE_USER")`.

## Required service configuration

Configure these values in the target service's ignored local `.env` or the deployment secret/configuration store. Use environment-specific URLs; never copy secrets or real tokens into source control.

```properties
# User requests routed through the API Gateway
JWT_ENABLED=true
JWT_ISSUER_URI=http://<gateway-host>:8080
JWT_JWK_SET_URI=http://<gateway-host>:8080/.well-known/jwks.json
JWT_AUDIENCE=stockastic

# Signed calls to /internal/v1/**
INTERNAL_AUTH_ENABLED=true
INTERNAL_AUTH_HEADER=X-Internal-Service-Token
INTERNAL_AUTH_ISSUER_URI=http://<gateway-host>:8080
INTERNAL_AUTH_JWK_SET_URI=http://<identity-host>:8081/.well-known/jwks.json
INTERNAL_AUTH_AUDIENCE=stockastic
INTERNAL_AUTH_ALLOWED_CALLERS=api-gateway,identity-service
```

Care points:

- Use the canonical `INTERNAL_AUTH_*` property names. Legacy names such as `INTERNAL_SERVICE_AUTH_ENABLED` are not bound by the current Trading configuration.
- `JWT_ENABLED=false` is not a development bypass for a route that still requires an authenticated authority; it causes every protected request to be unauthenticated.
- If `GATEWAY_ONLY_ENABLED=true`, configure the same non-empty Gateway proof secret and header names in both Gateway and the downstream service. Keep it `false` for direct local Postman testing only when that is an intentional local-development choice.
- The Gateway and service must use the exact same issuer and audience. A JWK may be available through either Identity or the Gateway route, but it must expose Identity's current public signing key.
- Do not log `Authorization`, access tokens, client secrets, refresh cookies, or database passwords.

## Database and Flyway checklist

For every entity that the service saves, there must be a matching migration in that service's own migration directory.

1. Confirm entity schema, table, columns, lengths, numeric precision/scale, nullable fields, generated identifiers, timestamps, unique keys, and indexes.
2. Add a new forward-only migration named `V<next>__<description>.sql` under `src/main/resources/db/migration`.
3. Create the table in the service-owned schema only. Use logical UUID references for data owned by another service; do not add cross-service foreign keys or write to another schema.
4. Add database constraints that protect durable invariants, such as positive quantity, valid order side, idempotency uniqueness, and required values for a `LIMIT` order.
5. Add indexes for the service's supported lookup paths, particularly idempotency keys and common owner/time queries.
6. Start the service with `FLYWAY_ENABLED=true` and verify the log contains `Successfully applied ... migration`.
7. Confirm the table and columns in PostgreSQL before exercising the API.

Never edit or delete a migration that has already been applied to a shared database. Correct it with a new forward migration.

When a response includes Hibernate-generated values such as `@CreationTimestamp` and `@UpdateTimestamp`, flush before mapping the response (`saveAndFlush`) or use another explicit persistence strategy. Otherwise the order may commit successfully while the API response incorrectly contains null timestamps.

## Safe end-to-end verification

1. Start Identity, Eureka, API Gateway, PostgreSQL, and the target service with their intended environment configuration.
2. Verify the Gateway and Identity JWK endpoints both return the expected key set:

   ```text
   GET http://<gateway-host>:8080/.well-known/jwks.json
   GET http://<identity-host>:8081/.well-known/jwks.json
   ```

3. Obtain a newly issued access token through the approved Identity login flow. Do not reuse an expired token or paste it into logs, source files, tickets, or shell history.
4. Send the request to the Gateway route, not directly to the service, unless performing a deliberate direct-service test:

   ```text
   POST http://<gateway-host>:8080/api/v1/<service>/<resource>
   Authorization: Bearer <fresh-access-token>
   Content-Type: application/json
   Idempotency-Key: <new-operation-key>
   ```

5. Record the returned correlation ID. Use it to inspect Gateway and service logs without exposing the token.
6. Verify the HTTP response, then query only the service-owned schema to confirm the row and the audit record where applicable.
7. Repeat the identical request with the same idempotency key and confirm the service handles it according to its documented idempotency contract.

## PostgreSQL inspection

For local Docker development, open a PostgreSQL shell with the database values from the service's `.env`:

```powershell
docker ps
docker exec -it stockastic-postgres-1 psql -U <DB_USERNAME> -d <database-name>
```

Then inspect the service's schema:

```sql
\dn
\dt <service_schema>.*
SELECT * FROM <service_schema>.flyway_schema_history ORDER BY installed_rank;
```

For Trading specifically:

```sql
SELECT order_id, user_id, order_side, order_type, quantity, order_status,
       idempotency_key, placed_at, updated_at
FROM trading.trade_order
ORDER BY placed_at DESC;

SELECT action, entity_id, outcome, reason_code, correlation_id, occurred_at
FROM trading.audit_log
ORDER BY occurred_at DESC;
```

## Failure diagnosis guide

| Symptom | Most likely cause | Check and fix |
| --- | --- | --- |
| `401 UNAUTHORIZED` at Gateway | Missing, malformed, expired, wrong issuer, wrong audience, or invalid signature | Use a fresh Identity token; compare `iss`, `aud`, JWK, and clock. |
| `401 UNAUTHORIZED` at the downstream service but not Gateway | Service JWT validation disabled or configured differently from Gateway | Set `JWT_ENABLED=true`; align issuer, JWK URI, audience, and authority conversion. |
| `403 FORBIDDEN` | Token is valid but has insufficient role/scope, or Gateway-only proof is missing | Check normalized `ROLE_*`/`SCOPE_*` authorities and the paired Gateway proof configuration. |
| `500`, SQL state `42P01`, relation does not exist | Entity was added without a Flyway migration | Add and apply the next service-owned migration. |
| API returns null generated timestamps | Entity was mapped before persistence flush | Flush before mapping or explicitly refresh generated values. |
| Gateway returns `503` for a routed service | Service is down, unregistered, or advertised with an unreachable host/port | Check `/actuator/health`, Eureka registration, instance host/IP, and port binding. |
| Flyway validation failure | An applied migration was edited or migration history differs | Restore the original applied migration and add a new forward migration. |

## Definition of done for each service

- The service starts with validated JWT and internal-auth configuration.
- Its public Gateway route accepts a fresh Identity token with the expected role/scope.
- Invalid, expired, wrong-issuer, wrong-audience, and insufficient-permission cases return safe `401` or `403` responses with no side effect.
- Every persisted entity has an owned, versioned Flyway migration.
- The migration applies on a clean database and upgrades the existing database.
- The happy-path request succeeds through the Gateway and persists only in the service-owned schema.
- Correlation IDs, audit records, idempotency behavior, and generated response fields are verified where the service supports them.
- Tokens, passwords, secrets, and private payloads do not appear in source control or logs.
