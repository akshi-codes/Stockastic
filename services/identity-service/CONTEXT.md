# Identity Service Context

This file is the single context register for the Identity Service. It records what
each production file does, why it exists, who uses it, and what dependencies or
contracts it participates in.

## Maintenance rules

- Add the explanation for the next reviewed production file to this file.
- Do not create another per-file context or explanation document inside the service.
- Review the existing entry before changing or deleting its source file.
- Keep this document synchronized with the code when a file's responsibility,
  callers, persistence contract, or security behavior changes.
- Test files are intentionally excluded from this register unless a production
  file cannot be understood without a specific test reference.
- Record dependencies as either external libraries/frameworks or internal service
  files. Do not list a file merely because it is in the same package.

## Reviewed production files

### `src/main/java/com/stockastic/identity/audit/AuditAction.java`

Purpose: defines the stable audit action values emitted by Identity.
It is a Java enum with four current actions.
`AUTHENTICATION_SUCCEEDED` represents successful authentication.
`AUTHENTICATION_FAILED` represents rejected authentication.
`REGISTRATION_SUCCEEDED` represents completed investor registration.
`REGISTRATION_FAILED` represents rejected or failed registration.
Each constant exposes its contract string through `value()`.
The contract string is persisted, for example `registration.succeeded`.
The Java enum name is used only inside source code.
`JwtIssuerController` uses the authentication actions.
`IdentityRegistrationService` uses the registration actions.
The value flows into `AuditEventCommand`.
`AuditEventService` and `AuditLogEntity` persist the resulting event.
External dependencies: none beyond Java enum support.
It does not access HTTP, security, configuration, or the database.
It prevents arbitrary action strings from being scattered through the service.
Keep existing values stable because reports and consumers may depend on them.
Add an explicit value before introducing a new auditable Identity operation.
Keep enum names readable because callers use them as implementation symbols.
Do not replace these constants with free-form strings in controllers or services.

### `src/main/java/com/stockastic/identity/audit/AuditEventCommand.java`

Purpose: carries one complete audit event from application code to persistence.
It is an internal command, not a REST request DTO.
It is also not a JPA entity and has no database annotations.
`actorType` and `actorId` identify the responsible actor.
`action` identifies the operation, normally from `AuditAction.value()`.
`entityType` and `entityId` identify the affected resource.
`outcome` and `reasonCode` describe the result.
`correlationId`, `traceId`, and `requestId` support diagnostics.
`beforeData` and `afterData` carry safe state snapshots.
`metadata` carries additional safe context.
`occurredAt` records the event timestamp.
`JwtIssuerController` creates authentication commands.
`IdentityRegistrationService` creates registration commands.
`AuditEventService` consumes the command.
`AuditLogEntity` maps it into the database representation.
`AuditRedactor` is applied later and is not called by this record.
External dependencies: `Instant`, `Map`, and `UUID` from Java.
The record is shallowly immutable; callers should pass immutable maps.
String fields remain contract-sensitive and require approved values.
This file is the boundary between business operations and audit persistence.

### `src/main/java/com/stockastic/identity/audit/AuditEventService.java`

Purpose: persists audit commands as service-owned `AuditLogEntity` rows.
It is a Spring `@Service` active only under the `database` profile.
`AuditLogRepository` performs the database save.
`AuditRedactor` sanitizes state and metadata while the entity is constructed.
`record()` handles normal audit events in the caller's transaction.
It uses `saveAndFlush()` so the audit insert is sent to the database immediately.
If normal audit persistence fails, the exception propagates to the caller.
This prevents a business operation from reporting durable success without audit evidence.
`recordFailure()` persists failure evidence in a separate transaction.
`REQUIRES_NEW` allows the failure record to commit even when the caller transaction rolls back.
`JwtIssuerController` uses `record()` for authentication events.
`IdentityRegistrationService` uses both methods for registration events.
The callers obtain it through `ObjectProvider` because local mode has no database bean.
External dependencies: Spring service/profile/transaction annotations and Lombok.
Internal dependencies: `AuditEventCommand`, `AuditLogEntity`, `AuditLogRepository`, and `AuditRedactor`.
It does not define audit fields or action values; those come from the command and `AuditAction`.
The database profile and audit migration must remain aligned with this service.
This file is justified as the transaction-aware persistence boundary for audit events.
Keep `recordFailure()` independent when failure evidence must survive rollback.
Do not bypass this service for direct audit-table writes.

### `src/main/java/com/stockastic/identity/audit/AuditLogEntity.java`

Purpose: maps one audit event to the Identity-owned `audit_log` table.
It is a JPA entity with `audit_id` as its UUID primary key.
The constructor copies fields from `AuditEventCommand`.
It hardcodes `service_name` as `identity-service`.
It currently writes `schema_version` as `1`.
Actor, action, entity, outcome, reason, correlation, trace, and request fields are persisted.
`beforeData`, `afterData`, and `metadata` are stored as PostgreSQL `jsonb`.
`AuditRedactor` filters those maps before assignment.
`occurredAt` stores the event timestamp as `Instant`/`TIMESTAMPTZ`.
`@Getter` exposes read access for JPA and application code.
`@NoArgsConstructor` supplies the constructor required by JPA.
Fields are marked `updatable = false` to express append-only intent.
The database migration defines the table, indexes, nullability, and schema-version check.
`AuditEventService` creates and saves this entity.
`AuditLogRepository` persists it through Spring Data JPA.
External dependencies: Jakarta Persistence, Hibernate JSON mapping, Lombok, and Java types.
Internal dependencies: `AuditEventCommand` and `AuditRedactor`.
The entity does not define audit actions or transaction boundaries.
The database must enforce true append-only behavior if updates must be technically impossible.
This file is justified as the persistence model for immutable audit evidence.

### `src/main/java/com/stockastic/identity/audit/AuditLogRepository.java`

Purpose: provides the Spring Data persistence interface for `AuditLogEntity`.
It extends `JpaRepository<AuditLogEntity, UUID>`.
`AuditLogEntity` is the managed entity type.
`UUID` is the entity identifier type.
Spring Data generates the implementation at runtime.
No repository implementation class is required.
`AuditEventService` is the only current production caller.
The service uses inherited `saveAndFlush()` to write audit records.
The inherited API also provides standard find, save, and delete methods.
No custom finder or audit query is currently defined here.
The repository relies on `AuditLogEntity` for table mapping.
It relies on Flyway V2 for the `audit_log` schema.
External dependencies: Spring Data JPA and Java `UUID`.
Internal dependency: `AuditLogEntity`.
It does not perform redaction, transaction setup, or action validation.
It does not itself guarantee append-only behavior.
The broad `JpaRepository` API technically exposes delete operations.
Callers must avoid deletes and direct writes outside `AuditEventService`.
This file is justified as the persistence adapter for audit records.

### `src/main/java/com/stockastic/identity/audit/AuditRedactor.java`

Purpose: allowlists audit-map keys before they reach persistence.
It is a Spring `@Component` shared by audit entity construction.
`SAFE_STATE_KEYS` controls `beforeData` and `afterData` fields.
State keys include status, lifecycle, eligibility, delivery, settlement, and reason values.
`SAFE_METADATA_KEYS` controls operational metadata.
Metadata keys include channel, source, attempts, IDs, job data, retries, policy, and reason.
`state()` filters a state map using the state allowlist.
`metadata()` filters a metadata map using the metadata allowlist.
Null or empty input becomes an immutable empty map.
Unknown keys are dropped rather than logged or stored.
Entries with null values are also dropped.
The result is collected into an unmodifiable map.
`AuditLogEntity` calls this component before assigning JSONB fields.
`AuditEventService` supplies the component to the entity constructor.
External dependencies: Spring `@Component` and Java `Map`/`Set` types.
Internal dependency: `AuditLogEntity` depends on its filtering methods.
It does not redact scalar audit columns such as action or actor type.
The allowlists must be updated when approved safe audit fields are added.
This file is justified as the final allowlist boundary before audit persistence.

### `src/main/java/com/stockastic/identity/config/CacheConfig.java`

Purpose: enables Spring caching and defines the service's Caffeine cache manager.
`@Configuration` registers this class as application configuration.
`@EnableCaching` activates Spring's cache annotations.
The manager currently declares one cache named `identity-scaffold`.
Entries expire five minutes after being written.
The maximum configured cache size is 1,000 entries.
Caffeine provides the in-memory cache implementation.
Spring exposes the manager as the application `CacheManager` bean.
No production class currently uses `@Cacheable`, `@CachePut`, or `@CacheEvict`.
The configured cache therefore appears to be legacy scaffold infrastructure.
It has no database, network, or cross-service behavior.
External dependencies: Spring cache and Caffeine.
Internal dependencies: none.
The direct Caffeine dependency is declared in `services/identity-service/pom.xml`.
The cache is local to one service instance and is not shared across replicas.
It has no persistence or restart recovery.
Cached identity/security data would require explicit TTL and invalidation review.
The `identity-scaffold` name should change if the cache gets a real owner.
This file is currently questionable unless scaffold compatibility still requires it.

### `src/main/java/com/stockastic/identity/config/ConsentPolicyProperties.java`

Purpose: binds the active registration consent document versions from configuration.
It uses the prefix `identity.consent-policy`.
The record contains `termsOfServiceVersion`.
It also contains `privacyNoticeVersion`.
Spring Boot binds YAML kebab-case names to these record components.
`IdentityServiceApplication` discovers the record through configuration-property scanning.
`currentVersion()` maps a consent type to its configured version.
`TERMS_OF_SERVICE` returns the terms-of-service version.
`PRIVACY_NOTICE` returns the privacy-notice version.
Unknown consent types return `null`.
`IdentityRegistrationService` uses it during consent validation.
The same service uses it to build the public registration-policy response.
Values come from `CONSENT_TERMS_VERSION` and `CONSENT_PRIVACY_VERSION`.
Defaults are defined in `application.yml`.
External dependencies: Spring Boot configuration-property binding.
Internal dependency: `IdentityRegistrationService`.
The class does not access the database or persist consent records.
Consent type matching is case-sensitive and string-based.
Version changes affect which registration requests are accepted.
This file is justified as the typed configuration boundary for consent policy.

### `src/main/java/com/stockastic/identity/config/CorrelationIdFilter.java`

Purpose: establishes one safe correlation ID for every HTTP request.
It extends Spring's `OncePerRequestFilter`.
The accepted header is `X-Correlation-Id`.
Only UUID-formatted caller values are accepted.
Missing or invalid values are replaced with a generated UUID.
The chosen value is stored as a request attribute.
The same value is returned in the response header.
The filter places it in SLF4J MDC as `correlationId`.
The MDC value is automatically removed when the request finishes.
`JwtIssuerController` reads the request attribute for audit events.
`GlobalExceptionHandler` uses it in error responses.
`IdentitySecurityErrorHandler` uses it for security failures.
The audit record stores it as `correlation_id`.
External dependencies: Servlet API, Spring Web, Spring component support, and SLF4J.
Internal dependencies: `JwtIssuerController`, `GlobalExceptionHandler`, and `IdentitySecurityErrorHandler`.
It does not authenticate the caller or validate business permissions.
It does not replace distributed tracing or request IDs.
The UUID restriction prevents arbitrary log-control strings from entering MDC.
This file is justified as the request-correlation boundary for logs, errors, and audit evidence.

### `src/main/java/com/stockastic/identity/config/CorsProperties.java`

Purpose: binds and validates the Identity Service CORS allowlist.
It uses the `cors` configuration prefix.
`allowedOrigins` contains comma-separated permitted browser origins.
`allowedMethods` contains comma-separated permitted HTTP methods.
`allowedHeaders` contains comma-separated permitted request headers.
`@Validated` enables Bean Validation during configuration binding.
`@NotBlank` rejects missing origin, method, or header configuration.
`isExplicitAllowListConfigured()` rejects the wildcard origin `*`.
This protects the service from combining wildcard origins with credentials.
`WebConfig` splits and applies these values to the MVC CORS registry.
`SecurityConfig` enables Spring Security CORS processing.
Defaults are defined in `application.yml` and may be overridden by environment variables.
External dependencies: Spring Boot configuration binding, validation, and Java `Arrays`.
Internal dependency: `WebConfig`.
The class does not authenticate users or authorize API operations.
It does not control the Gateway's separate CORS policy.
Origin values are string-based and must match browser origins exactly.
Changing this configuration changes which frontends can call the service directly.
This file is justified as the typed validation boundary for service-local CORS policy.

### `src/main/java/com/stockastic/identity/config/DatabaseProperties.java`

Purpose: binds and validates database connection settings for the database profile.
It uses the `spring.datasource` configuration prefix.
The record contains JDBC `url`, `username`, and `password`.
Each field must be non-blank when the profile is active.
`@Validated` triggers startup validation.
`@Profile("database")` prevents this bean from existing in local mode.
The database profile reads values from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
`application-database.yml` supplies those environment-backed properties.
Spring Boot uses the same datasource prefix for the actual connection configuration.
`IdentityServiceApplication` discovers this record through configuration scanning.
Database-backed services and audit persistence require the database profile.
The local profile intentionally avoids database startup and credentials.
External dependencies: Spring Boot property binding, validation, and profiles.
Internal dependencies: `application-database.yml` and the database-profile services.
The password is held in configuration memory but is not logged by this class.
This class does not open connections, run migrations, or validate database reachability.
Missing credentials fail startup rather than producing a partially configured service.
Environment files must contain placeholders only and never committed real passwords.
This file is justified as the database-profile configuration and validation boundary.

### `src/main/java/com/stockastic/identity/config/GatewayAccessProperties.java`

Purpose: binds and validates the shared-secret settings for Gateway-only access.
It uses the `security.gateway` configuration prefix.
`onlyEnabled` turns the Gateway boundary check on or off.
`headerName` identifies the request header carrying the Gateway value.
`requiredValue` stores the configured shared secret in application memory.
`@Validated` enables startup validation of the properties.
`headerName` must not be blank.
`isTokenConfiguredWhenEnabled()` requires a non-blank secret when protection is enabled.
`GatewayOnlyFilter` consumes these properties for `/api/v1/**` requests.
The filter compares the supplied and configured values in constant time.
The secret is never intended to be logged or returned in an error response.
Configuration comes from `GATEWAY_ONLY_ENABLED`, `GATEWAY_REQUEST_HEADER`, and `GATEWAY_REQUEST_TOKEN`.
Defaults are defined in `application.yml` and placeholders in `.env.example`.
External dependencies: Spring Boot binding, validation, and Java Bean Validation.
Internal dependency: `GatewayOnlyFilter`.
This class does not authenticate JWTs or authorize user roles.
It does not protect internal token routes, actuator routes, or JWK routes.
The Gateway secret is a boundary check, not a replacement for service security.
Review the `application.yml` and `.env.example` enabled defaults for consistency.
This file is justified as the typed configuration boundary for Gateway-only access.

### `src/main/java/com/stockastic/identity/config/GatewayOnlyFilter.java`

Purpose: rejects browser/API requests that bypass the configured API Gateway.
It is a `OncePerRequestFilter` with high request-processing priority.
The filter is active only when `GatewayAccessProperties.onlyEnabled()` is true.
It checks only paths beginning with the context path plus `/api/v1/`.
Internal routes, actuator routes, and JWK routes bypass this filter.
It reads the configured Gateway header from the request.
It compares the supplied value with the configured secret in constant time.
Missing, blank, or mismatched values are rejected.
Rejected requests are written through `IdentitySecurityErrorHandler`.
Valid requests continue through the servlet filter chain.
`GatewayAccessProperties` supplies the enable flag, header name, and secret.
`IdentitySecurityErrorHandler` supplies the safe 403 response.
External dependencies: Servlet API, Spring Web, Spring ordering, and Lombok.
Internal dependencies: `GatewayAccessProperties` and `IdentitySecurityErrorHandler`.
It does not validate JWTs or assign user authorities.
It is an edge-boundary check, not complete authentication.
The shared secret must never be logged or exposed in error responses.
Its route-prefix check must stay aligned with public Gateway routes.
This file is justified as the service-side Gateway isolation filter.

### `src/main/java/com/stockastic/identity/config/IdentitySecurityErrorHandler.java`

Purpose: converts Spring Security failures into the service's safe JSON error shape.
It implements both `AuthenticationEntryPoint` and `AccessDeniedHandler`.
`commence()` handles unauthenticated requests with HTTP 401.
`handle()` handles authenticated users without permission with HTTP 403.
`writeGatewayDenied()` handles requests that bypass the Gateway.
`writeInternalAuthenticationFailure()` handles invalid internal service identity.
Each response uses a safe code and message without exception details.
The `WWW-Authenticate` header is added for bearer authentication failures.
The response content type is `application/json` with UTF-8 encoding.
`ApiErrorResponse` is serialized through the injected `ObjectMapper`.
The correlation ID is copied into both the response and error payload.
The handler reads the filter request attribute before falling back to the header.
If neither exists, it generates a UUID for the error response.
`SecurityConfig` registers it for authentication and authorization failures.
`GatewayOnlyFilter` and internal-authentication paths call its public helpers.
External dependencies: Spring Security, Servlet API, Jackson, and Java time/UUID.
Internal dependencies: `ApiErrorResponse` and `CorrelationIdFilter`.
It does not decide whether access is allowed; it only formats failures.
Fallback correlation handling should remain consistent with the correlation filter.
This file is justified as the centralized security-error response boundary.

### `src/main/java/com/stockastic/identity/config/InternalServiceAuthenticationFilter.java`

Purpose: validates signed service JWTs on protected internal routes.
It is a final `OncePerRequestFilter` installed by `SecurityConfig`.
It skips processing when internal authentication is disabled.
It skips non-`/internal/v1/` paths.
It skips the public Basic-credential token-issuance route.
It reads the configured internal token header.
It decodes the token with the supplied `JwtDecoder`.
It requires `token_type=service` and `scope=internal`.
It requires the token `service_name` to be in the configured caller allowlist.
Valid tokens create a Spring `Authentication` with service authorities.
The authorities include `SERVICE_IDENTITY` and a caller-specific authority.
Invalid tokens clear the security context but allow the chain to continue.
Spring Security later rejects protected requests that lack required authority.
`InternalServiceAuthenticationProperties` supplies policy and header settings.
`SecurityConfig` supplies the decoder and registers the filter after bearer processing.
External dependencies: Servlet API, Spring Security, JWT decoder, and Spring utilities.
Internal dependencies: `InternalServiceAuthenticationProperties`.
It does not issue tokens or validate user JWTs.
The token value is retained as authentication credentials and must not be logged.
This file is justified as the receiver-side internal service-token boundary.

### `src/main/java/com/stockastic/identity/config/InternalServiceAuthenticationProperties.java`

Purpose: binds and validates signed service-to-service authentication policy.
It uses the `stockastic.security.internal` configuration prefix.
`enabled` controls whether internal authentication is active.
`headerName` identifies the header carrying a service JWT.
`issuerUri`, `jwkSetUri`, and `audience` define token trust settings.
`serviceName` identifies this Identity service in shared configuration.
`tokenTtl` defaults to 60 seconds when omitted.
`allowedCallers` lists services permitted to call protected internal routes.
`clientSecrets` maps configured caller IDs to Basic-token issuance secrets.
The compact constructor defensively copies lists and maps.
`isCompleteWhenEnabled()` requires issuer, key source, audience, and positive TTL.
`hasClientSecretsForConfiguredCallers()` requires a secret for every allowed caller.
`isCallerAllowed()` performs exact caller-name allowlist matching.
`JwtIssuerController` uses the values to issue service tokens.
`InternalServiceAuthenticationFilter` uses the values to validate receivers.
External dependencies: Spring Boot binding/validation and Java collections/time.
Internal dependencies: `JwtIssuerController` and `InternalServiceAuthenticationFilter`.
Secrets are held in memory and must never be logged or committed.
Caller names are case-sensitive during allowlist matching.
This file is justified as the canonical internal-authentication configuration boundary.

### `src/main/java/com/stockastic/identity/config/JacksonConfig.java`

Purpose: configures Jackson to reject unknown JSON request properties.
It is registered as Spring configuration.
The bean returns a `Jackson2ObjectMapperBuilderCustomizer`.
The customizer enables `FAIL_ON_UNKNOWN_PROPERTIES`.
Unknown fields in deserialized requests therefore cause a request failure.
This protects DTO contracts from silently ignored client mistakes.
It applies to the application ObjectMapper built by Spring Boot.
`IdentitySecurityErrorHandler` uses the resulting ObjectMapper for error JSON.
Request controllers receive the same application-level deserialization policy.
External dependencies: Jackson databind and Spring Boot Jackson customization.
Internal dependencies: none directly.
It does not validate field values or define DTO schemas.
It does not control serialization of unknown response fields.
The setting can make additive client payload fields breaking for older consumers.
Any standalone test ObjectMapper must enable the same feature for parity.
The configuration is global within this service rather than route-specific.
It should remain aligned with the service REST compatibility policy.
This file is justified as the central request-contract strictness configuration.

### `src/main/java/com/stockastic/identity/config/JwtAuthenticationProperties.java`

Purpose: binds validation settings for incoming user JWTs.
It uses the `security.jwt` configuration prefix.
`enabled` controls whether the resource-server JWT path is activated.
`issuerUri` identifies the trusted token issuer when configured.
`jwkSetUri` identifies the trusted public-key endpoint when configured.
`audience` identifies the expected JWT audience.
`isKeySourceConfiguredWhenEnabled()` requires an issuer or JWK source when enabled.
`isAudienceConfiguredWhenEnabled()` requires an audience when enabled.
Validation is conditional so disabled local JWT mode can omit these values.
`SecurityConfig` uses this record to create the user `JwtDecoder`.
`SecurityConfig` also uses it to build issuer and audience validators.
External dependencies: Spring Boot binding/validation and Java strings.
Internal dependency: `SecurityConfig`.
It validates incoming tokens but does not issue them.
It is separate from `JwtIssuerProperties`, which configures the development issuer.
Both records share `security.jwt` and must remain semantically aligned.
JWK and issuer endpoints must be trusted deployment values, not arbitrary callers.
Changing audience or issuer settings can invalidate existing user tokens.
This file is justified as the user-token validation configuration boundary.

### `src/main/java/com/stockastic/identity/config/JwtIssuerConfig.java`

Purpose: creates the signing components used by the local JWT issuer.
The configuration is active only when `security.jwt.enabled=true`.
`jwtSigningKey()` generates a 2048-bit RSA key at application startup.
The key receives a random development-oriented key ID.
`jwkSource()` exposes the public signing key to Nimbus JWT infrastructure.
`jwtEncoder()` creates the `NimbusJwtEncoder` used to sign tokens.
`JwtIssuerController` consumes the signing key and encoder.
`SecurityConfig` separately creates decoders for incoming JWT validation.
External dependencies: Nimbus JOSE/JWT, Spring Boot conditions, and Spring Security OAuth2.
Internal dependencies: `JwtIssuerController` and `SecurityConfig` bean wiring.
The private key exists only in application memory.
All issued tokens become invalid after a restart because the key is regenerated.
This is suitable for the current development issuer, not durable production signing.
The JWK endpoint must expose the matching public key while the process is running.
The key size is fixed at 2048 bits.
There is no key rotation, persistence, or external key-management integration.
Production use would require a persistent or managed signing-key strategy.
This file is justified for the current development JWT issuance path.

### `src/main/java/com/stockastic/identity/config/JwtIssuerProperties.java`

Purpose: binds settings for the Identity Service's development JWT issuer.
It uses the same `security.jwt` prefix as `JwtAuthenticationProperties`.
`enabled` controls whether issuer infrastructure is expected.
`issuer` identifies the issuer claim placed in tokens.
`audience` identifies the audience claim placed in tokens.
`accessTokenTtl` controls token lifetime.
`devUsername` and `devPassword` provide the development login fixture.
`devRole` supplies the role claim for the development user.
`@NotBlank` requires issuer and audience values.
`isDevFixtureConfiguredWhenEnabled()` requires development credentials when enabled.
`JwtIssuerController` uses every issuer field except validation metadata directly.
`JwtIssuerConfig` uses the enabled property to create signing beans.
External dependencies: Spring Boot binding/validation and Java `Duration`.
Internal dependencies: `JwtIssuerController` and `JwtIssuerConfig`.
The development password is sensitive and must come from local environment configuration.
This record configures token issuance, not incoming user-token validation.
The shared prefix creates a coupling with `JwtAuthenticationProperties`.
Token TTL and fixture credentials require operational security review before production use.
This file is justified for the current development authentication contract.

### `src/main/java/com/stockastic/identity/config/OpenApiConfig.java`

Purpose: creates the OpenAPI metadata document for the Identity Service.
It registers an `OpenAPI` bean with Springdoc/OpenAPI integration.
The title comes from `ServiceProperties.displayName()`.
The description comes from configured service responsibilities.
The description also documents Gateway-only public registration behavior.
The API document version is currently `0.1.0-SNAPSHOT`.
`ServiceProperties` is injected through Lombok constructor generation.
External dependencies: Spring configuration, Lombok, and Swagger OpenAPI models.
Internal dependency: `ServiceProperties`.
It documents metadata only and does not create or secure endpoints.
It does not generate controllers or validate request contracts.
The description contains a static registration-policy statement.
That statement must be updated if Gateway or rate-limit behavior changes.
The OpenAPI version should be reviewed when the public contract is versioned.
The generated document should not expose secrets or internal credentials.
The class has no database, cache, or runtime business dependency.
It is loaded as application configuration during startup.
This file is justified as the service-level API documentation metadata source.

### `src/main/java/com/stockastic/identity/config/PasswordHashingProperties.java`

Purpose: binds and validates the BCrypt work factor used for passwords.
It uses the `identity.security.password-hashing` prefix.
`bcryptStrength` controls the computational cost of BCrypt hashing.
The compact constructor rejects strengths below 10.
It also rejects strengths above 31.
Invalid values fail while the configuration object is created.
`SecurityConfig` uses the value to construct `BCryptPasswordEncoder`.
The property is used for newly encoded passwords, not for plaintext comparison.
External dependencies: Spring Boot configuration binding and Java record support.
Internal dependency: `SecurityConfig`.
It does not hash passwords itself.
It does not store passwords or access user credentials.
Higher strength increases password resistance and request CPU cost.
The chosen value should be benchmarked in the deployment environment.
Changing it does not automatically rehash existing stored credentials.
The current constructor validation is independent of Bean Validation annotations.
The property must remain externalized rather than hardcoded in security code.
This file is justified as the typed password-cost configuration boundary.

### `src/main/java/com/stockastic/identity/config/SecurityConfig.java`

Purpose: defines the Identity Service's Spring Security filter chain and token rules.
It enables method security and stateless session handling.
CSRF is disabled because the service uses stateless token-based APIs.
CORS is delegated to the configured MVC CORS policy.
Authentication and access-denied failures use `IdentitySecurityErrorHandler`.
Health, info, JWK, registration, login, refresh, and service-token routes are public.
Other internal routes require `SERVICE_IDENTITY` authority.
Admin KYC routes require admin or reviewer authorities.
Protected identity routes require `USER_CONTEXT`.
Other `/api/v1/**` routes require authentication.
All unmatched routes are denied.
When enabled, user JWTs are decoded and validated for issuer and audience.
The internal decoder validates issuer and audience for service JWTs.
`InternalServiceAuthenticationFilter` is added after bearer-token processing.
JWT claims are converted into normalized role and scope authorities.
User/investor roles also receive `USER_CONTEXT`.
External dependencies: Spring Security, OAuth2 JWT, and Spring configuration.
Internal dependencies: all JWT properties, security error handler, CORS, and internal filter classes.
This file is justified as the central authentication and authorization policy.

### `src/main/java/com/stockastic/identity/config/ServiceProperties.java`

Purpose: binds and validates basic service identity and ownership metadata.
It uses the `service` configuration prefix.
`name` must be lowercase kebab-case.
`displayName` is the human-readable service title.
`port` must be positive.
`ownedSchema` must be lowercase and use underscore naming.
`responsibilities` describes the service's declared responsibilities.
`@Validated` activates startup validation.
`isIdentitySchemaOwnedByThisService()` requires exactly the `identity` schema.
`OpenApiConfig` uses the display name and responsibilities.
External dependencies: Spring Boot binding/validation and Jakarta Bean Validation.
Internal dependency: `OpenApiConfig`.
The schema assertion reinforces service-owned database boundaries.
It does not create the schema or run migrations.
The values are sourced from environment-backed `application.yml` properties.
Changing the service name can affect discovery and operational metadata.
Changing the owned schema requires migration and ownership review.
This file is justified as the service identity and ownership configuration boundary.

### `src/main/java/com/stockastic/identity/config/StructuredLoggingConfig.java`

Purpose: reserves a Spring configuration location for structured logging policies.
The class currently contains no beans or executable behavior.
`@Configuration` registers an empty configuration class.
The source comment identifies log enrichment and redaction as the intended future use.
Current correlation enrichment is handled by `CorrelationIdFilter` and MDC.
Current audit redaction is handled by `AuditRedactor`.
No production class currently injects this configuration directly.
External dependency: Spring configuration support.
Internal dependencies: none.
It does not configure appenders, encoders, log levels, or JSON output.
It does not redact log messages by itself.
It does not add fields to the logging MDC.
Removing it would not currently remove active logging behavior.
Keeping it may provide a designated home for future service-wide logging policy.
Any future behavior should be implemented explicitly rather than assumed from the class name.
Its placeholder status should be documented in the service logging setup.
This file is currently a reserved extension point, not an active feature.
Keep or remove it based on whether the planned logging configuration will use it.

### `src/main/java/com/stockastic/identity/config/WebConfig.java`

Purpose: applies the validated CORS properties to Spring MVC routes.
It implements `WebMvcConfigurer` and overrides `addCorsMappings()`.
The mapping applies to all paths with `/**`.
Origins, methods, and headers come from `CorsProperties`.
Comma-separated values are split and trimmed by `csv()`.
Blank entries are removed before registration.
Credentials are enabled for browser requests.
`CorsProperties` prevents wildcard origins when credentials are enabled.
`SecurityConfig` enables Spring Security's use of the CORS configuration.
The configuration applies to the service's direct HTTP surface.
It does not configure Gateway CORS policy.
It does not authenticate requests or authorize users.
External dependencies: Spring MVC, Spring configuration, Lombok, and Java Arrays.
Internal dependency: `CorsProperties`.
The broad `/**` mapping requires careful origin and header configuration.
Allowed headers currently include Authorization, content type, correlation, and idempotency headers.
Changing these values can affect browser preflight and credentialed requests.
This file is justified as the MVC CORS adapter for typed service configuration.
