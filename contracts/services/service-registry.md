# Service Registry Contract

Status: Approved  
Version: v1  
Owner: Platform / Service Registry

## Ownership

The Service Registry owns runtime service discovery metadata for local, test, and production profiles. It uses Eureka Server behavior and owns no business records, domain schemas, repositories, or domain events.

## Public and Internal Endpoints

| Endpoint | Method | Access | Contract |
| --- | --- | --- | --- |
| `/actuator/health` | GET | Environment policy | Returns aggregate health status for probes and smoke checks |
| `/actuator/health/liveness` | GET | Environment policy | Returns liveness state |
| `/actuator/health/readiness` | GET | Environment policy | Returns readiness state |
| `/actuator/info` | GET | Environment policy | Returns non-sensitive build/runtime info |
| `/eureka/apps` | GET/POST | Registered services / environment policy | Eureka service discovery registry |
| `/eureka/apps/{appName}` | GET/POST | Registered services / environment policy | App registration and lookup |
| `/eureka/apps/{appName}/{instanceId}` | GET/DELETE | Registered services / environment policy | Instance lookup and deregistration |

## Required Behavior

1. Standalone registry configuration disables self-registration and registry fetching.
2. Profiles `local`, `test`, and `prod` externalize port and client-facing registry settings.
3. Health probes are available for Docker Compose and deployment readiness checks.
4. Registered services include service name, instance ID, health URL, status URL, and non-sensitive metadata.

## Forbidden Behavior

1. No business database, schema, JPA entity, or domain repository.
2. No authentication/session, trading, portfolio, KYC, notification, market, or AI business logic.
3. No committed credentials or secrets in profile configuration.

## Verification

- Spring context loads with Eureka Server enabled.
- Health endpoints return `UP` in local/test profile.
- Registration and deregistration behavior follows Eureka semantics.
- Configuration inspection confirms zero hard-coded secrets.
