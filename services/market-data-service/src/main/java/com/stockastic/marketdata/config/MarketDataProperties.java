package com.stockastic.marketdata.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;


/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * 
 * Configuration properties for the Market Data Service.
 * This class holds various nested configuration classes for different aspects
 * of the service, such as service metadata, gateway settings, security,
 * CORS, provider integration, file storage, rate limiting, scheduling,
 * discovery, observability, websocket, and importer settings.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "stockastic")
public class MarketDataProperties {
    @Valid
    private Service service = new Service();
    @Valid
    private Gateway gateway = new Gateway();
    @Valid
    private Security security = new Security();
    @Valid
    private Cors cors = new Cors();
    @Valid
    private Provider provider = new Provider();
    @Valid
    private FileStorage file = new FileStorage();
    @Valid
    private RateLimit rateLimit = new RateLimit();
    @Valid
    private Schedule schedule = new Schedule();
    @Valid
    private Discovery discovery = new Discovery();
    @Valid
    private Observability observability = new Observability();
    @Valid
    private Websocket websocket = new Websocket();
    @Valid
    private Importer importer = new Importer();
    @Valid
    private Quote quote = new Quote();

    /**
     * Service-related configuration properties.
     */
    @Getter
    @Setter
    public static class Service {
        @NotBlank
        private String name;
        @NotBlank
        private String displayName;
        @NotBlank
        private String ownedSchema;
        @NotBlank
        private String responsibilities;
    }

    /**
     * Gateway-related configuration properties.
     */
    @Getter
    @Setter
    public static class Gateway {
        @NotBlank
        private String baseUrl;
        private String publicAccess;
    }

    /**
     * Security-related configuration properties.
     */
    @Getter
    @Setter
    public static class Security {
        @Valid
        private Jwt jwt = new Jwt();
        @Valid
        private GatewayIdentity gatewayIdentity = new GatewayIdentity();

        @Getter
        @Setter
        public static class Jwt {
            private boolean enabled;
            private String issuerUri;
            private String jwkSetUri;
            private String audience;

            @AssertTrue(message = "stockastic.security.jwt.issuer-uri, jwk-set-uri, and audience are required when JWT is enabled")
            public boolean isCompleteWhenEnabled() {
                return !enabled || (issuerUri != null && !issuerUri.isBlank()
                        && jwkSetUri != null && !jwkSetUri.isBlank()
                        && audience != null && !audience.isBlank());
            }
        }

        @Getter
        @Setter
        public static class GatewayIdentity {
            private boolean enabled;
            @NotBlank
            private String headerName;
            @NotBlank
            private String serviceName;
            private String token;

            @AssertTrue(message = "stockastic.security.gateway-identity.token is required when Gateway-only enforcement is enabled")
            public boolean isCompleteWhenEnabled() {
                return !enabled || (token != null && !token.isBlank());
            }
        }
    }

    /**
     * CORS-related configuration properties.
     */
    @Getter
    @Setter
    public static class Cors {
        @NotBlank
        private String allowedOrigins;
    }

    /**
     * Provider-related configuration properties.
     */
    @Getter
    @Setter
    public static class Provider {
        private boolean enabled;
        private String baseUrl;
        private String apiKey;

        @AssertTrue(message = "stockastic.provider.base-url and api-key are required when provider integration is enabled")
        public boolean isCompleteWhenEnabled() {
            return !enabled || (baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank());
        }
    }

    /**
     * File storage-related configuration properties.
     */
    @Getter
    @Setter
    public static class FileStorage {
        private boolean enabled;
        @NotBlank
        private String imageDirectory;
    }

    /**
     * Rate limit-related configuration properties.
     */
    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled;
        @Min(1)
        @Max(100000)
        private int requestsPerMinute;
        @Min(1)
        private int burstCapacity;
    }

    /**
     * Schedule-related configuration properties.
     */
    @Getter
    @Setter
    public static class Schedule {
        private boolean enabled;
        @NotBlank
        private String priceRefreshCron;
    }

    /**
     * Discovery-related configuration properties.
     */
    @Getter
    @Setter
    public static class Discovery {
        private boolean enabled;
        private String eurekaUrl;
        @NotBlank
        private String instanceId;
        @Valid
        private Pagination pagination = new Pagination();

        @AssertTrue(message = "stockastic.discovery.eureka-url is required when discovery is enabled")
        public boolean isCompleteWhenEnabled() {
            return !enabled || (eurekaUrl != null && !eurekaUrl.isBlank());
        }

        @Getter
        @Setter
        public static class Pagination {
            @Min(1)
            @Max(1000)
            private int defaultPageSize = 20;
            @Min(1)
            @Max(10000)
            private int maxPageSize = 100;
        }
    }

    /**
     * Observability-related configuration properties.
     */
    @Getter
    @Setter
    public static class Observability {
        @NotBlank
        private String correlationHeader;
        private boolean structuredLogging;
    }

    /**
     * Websocket-related configuration properties.
     */
    @Getter
    @Setter
    public static class Websocket {
        @NotBlank
        private String pricePath;
        private boolean nativeSupport;
    }

    @Getter
    @Setter
    /**
     * Importer-related configuration properties.
     */
    public static class Importer {
        private boolean enabled;
        @NotBlank
        private String source;
        @NotBlank
        private String approvedProvider;
        @Min(1)
        @Max(100000)
        private int initialCatalogSize;
        @Valid
        private Processing processing = new Processing();

        @Getter
        @Setter
        public static class Processing {
            @Min(1)
            @Max(1000)
            private int batchSize;
            @Min(1)
            @Max(3600)
            private int rowTimeoutSeconds;
        }
    }

    /**
     * Quote retrieval policy. Values are externalized so operational limits can
     * change without turning market-data source behavior into code constants.
     */
    @Getter
    @Setter
    public static class Quote {
        private boolean redisAvailable = true;
        @Valid
        private Cache cache = new Cache();
        @Valid
        private Refresh refresh = new Refresh();
        @Valid
        private ProviderPolicy provider = new ProviderPolicy();

        @Getter
        @Setter
        /**
         * Cache-related configuration properties.
         */
        public static class Cache {
            @NotNull private Duration freshTtl = Duration.ofSeconds(60);
            @NotNull private Duration delayedThreshold = Duration.ofMinutes(5);
            @NotNull private Duration staleRetention = Duration.ofMinutes(15);

            @AssertTrue(message = "stockastic.quote.cache durations must be positive")
            public boolean isDurationsPositive() {
                return isPositive(freshTtl) && isPositive(delayedThreshold) && isPositive(staleRetention);
            }
        }

        @Getter
        @Setter
        /**
         * Refresh-related configuration properties.
         */
        public static class Refresh {
            @NotNull private Duration hardTimeout = Duration.ofSeconds(8);
            @NotNull private Duration flightWait = Duration.ofSeconds(8);
            @NotNull private Duration flightLease = Duration.ofSeconds(10);
            @NotNull private Duration providerCooldown = Duration.ofSeconds(60);

            @AssertTrue(message = "stockastic.quote.refresh.flight-lease must exceed hard-timeout")
            public boolean isLeaseLongerThanHardTimeout() {
                return flightLease != null && hardTimeout != null && flightLease.compareTo(hardTimeout) > 0;
            }

            @AssertTrue(message = "stockastic.quote.refresh durations must be positive")
            public boolean isDurationsPositive() {
                return isPositive(hardTimeout) && isPositive(flightWait) && isPositive(flightLease)
                        && isPositive(providerCooldown);
            }
        }

        @Getter
        @Setter
        /**
         * Provider policy-related configuration properties.
         */
        public static class ProviderPolicy {
            @NotBlank private String baseUrl = "https://query1.finance.yahoo.com";
            @NotNull private Duration timeout = Duration.ofSeconds(3);
            @PositiveOrZero private int retries = 1;
            @NotNull private Duration retryBackoffCap = Duration.ofSeconds(1);
            @Positive private int requestsPerSecond = 2;
            @Positive private int maxConcurrency = 4;
            @Positive private int circuitFailureThreshold = 5;
            @NotNull private Duration circuitOpenDuration = Duration.ofSeconds(30);

            @AssertTrue(message = "stockastic.quote.provider durations must be positive")
            public boolean isDurationsPositive() {
                return isPositive(timeout) && isPositive(retryBackoffCap) && isPositive(circuitOpenDuration);
            }
        }

        /**
         * Utility methods for validating durations.
         */
        private static boolean isPositive(Duration duration) {
            return duration != null && !duration.isNegative() && !duration.isZero();
        }
    }
}
