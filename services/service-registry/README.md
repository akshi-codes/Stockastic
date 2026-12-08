# Service Registry

The Service Registry is the Stockastic Eureka Server. It is the discovery authority for
Gateway, Identity, Market Data, Trading, Portfolio, Notification, and Market AI.

## Run locally

```powershell
$env:SERVICE_PORT = "8761"
mvn.cmd spring-boot:run
```

The registry UI is available at `http://localhost:8761/`.

Health probes are available at:

- `http://localhost:8761/actuator/health/liveness`
- `http://localhost:8761/actuator/health/readiness`

The registry does not register itself or fetch its own registry. Client services must use
`eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/` and a stable
`spring.application.name` when their PLAT-002 registration work is implemented.

Eureka self-preservation is enabled by default so temporary heartbeat loss does not cause
mass deregistration. Tune it only through environment variables; do not hard-code host
addresses in business code.
