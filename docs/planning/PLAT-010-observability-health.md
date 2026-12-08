# PLAT-010 Observability and health conventions

## Scope

All eight Spring deployables expose the same safe operational surface:

- `/actuator/health/liveness` reports process health only.
- `/actuator/health/readiness` reports readiness and dependency state without
  exposing component details.
- `/actuator/metrics` exposes Micrometer measurements with an `application`
  tag. Prometheus scraping can be enabled by the deployment profile when the
  Prometheus registry is present.
- `/actuator/info` identifies the service and its responsibility.
- Every HTTP request returns or propagates `X-Correlation-Id`; safe IDs are
  placed in the logging MDC.

The service registry is included in the convention even though it does not
register with Eureka. Placeholder services still use the same health and
correlation contract so operational tooling does not need service-specific
exceptions.

## Logging and redaction

Production console output uses Spring Boot structured logging. The default
format is Logstash JSON; Trading retains ECS as its default because its
existing deployment contract uses ECS. `LOG_FORMAT` can select the format per
environment. The structured JSON exclusion list is configurable through
`LOG_REDACT_FIELDS` and defaults to password, token, secret, authorization,
OTP, document, bank-account, and API-key fields.

Operational logs must contain service name, level, timestamp, message and
correlation ID only. Request bodies, credentials, KYC documents, raw provider
payloads and full financial data are not diagnostic fields.

## Operational queries

The following measurements are the minimum dashboard inputs:

- `http.server.requests`: request rate, latency and error rate by service and
  safe route tag.
- `executor.active` and `executor.queued`: scheduled/outbox worker pressure
  where a worker exists.
- `jvm.memory.used` and `process.uptime`: process capacity and restart clues.
- `tomcat.sessions.active.current` where the servlet container exposes it.
- `spring.cloud.loadbalancer.requests` and WebSocket connection counters where
  the owning service provides them.

Health dashboards must show liveness, readiness, dependency status, scheduled
or outbox failures, and real-time channel state as separate panels. A degraded
dependency must not be represented as a healthy value or as a zero business
value.

## Verification

Run `scripts/verify-observability-conventions.ps1` from the repository root.
It checks all eight application configurations for the shared endpoint,
metrics, structured logging and redaction settings and verifies that every
servlet service has a correlation filter.
