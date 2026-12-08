# PLAT-002: Service registration and discovery

Phase 2 configures Eureka clients for the bootable service modules and records the
registration contract for the remaining service placeholders. The Eureka server itself
is not a client and must keep registration and registry fetching disabled.

## Registration inventory

| Service | Stable Eureka service ID | Phase 2 status | Owner |
|---|---|---|---|
| Gateway | `api-gateway` | Live registration verified | Naveen |
| Identity | `identity-service` | Live registration verified | Backend |
| Market Data | `market-data-service` | Live registration verified | Backend |
| Trading | `trading-service` | Live registration verified | Backend |
| Portfolio | `portfolio-service` | Live registration verified | Backend |
| Notification | `notification-service` | Live registration and multi-instance behavior verified | TBD |
| Market AI | `market-ai-service` | Live registration verified | TBD |

## Client contract

Bootable clients use the following environment-driven settings:

```yaml
eureka:
  client:
    register-with-eureka: true
    fetch-registry: true
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka/}
```

Each client gets a stable `spring.application.name` and an instance ID derived from
the service name and port. The registry URL is configuration, not business code.

Notification and Market AI are intentionally registration-only placeholders. They provide
no business behavior, persistence, or domain endpoints; their application configuration
can be extended when the service implementations are approved.

## Phase 3 verification

Run the repeatable local verification harness from the repository root:

```powershell
.\scripts\verify-eureka-registration.ps1
```

The harness starts the registry and all seven non-registry services with the local
profile, waits for readiness, verifies each stable service ID in Eureka, interrupts and
restarts the registry while checking client readiness and registration recovery, starts a
second Notification instance, verifies lookup returns both instances, and verifies Eureka
deregistration returns the registry to one instance. Logs are written under
`target/eureka-verification/`, which is ignored and must not contain secrets.

The registry keeps self-preservation enabled and exposes separate liveness and readiness
probes. A registry outage is therefore observable through the registry health endpoint
and client logs; clients use the configured Eureka retry/heartbeat behavior instead of a
busy registration loop. Service business code must continue to treat discovery as
metadata and must not embed host addresses.
