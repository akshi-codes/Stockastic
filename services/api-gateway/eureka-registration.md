# Eureka registration

The Gateway registers as `api-gateway` and discovers backend services through Eureka.
Set `EUREKA_CLIENT_ENABLED=true` and provide `EUREKA_SERVICE_URL` before local startup.
Gateway routing remains the public entry boundary; service host addresses must not be
hard-coded in route or business logic.
