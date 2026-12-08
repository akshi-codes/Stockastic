package com.stockastic.marketdata;

import com.stockastic.marketdata.config.DatabaseProperties;
import com.stockastic.marketdata.config.MarketDataProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigurationPropertiesTest {
    private static final String[] REQUIRED_PROPERTIES = {
            "stockastic.service.name=market-data-service",
            "stockastic.service.display-name=Market Data Service",
            "stockastic.service.owned-schema=market_data",
            "stockastic.service.responsibilities=Stock master and market data",
            "stockastic.gateway.base-url=http://localhost:8080",
            "stockastic.gateway.public-access=gateway-only",
            "stockastic.security.jwt.enabled=false",
            "stockastic.security.jwt.audience=stockastic",
            "stockastic.security.gateway-identity.enabled=false",
            "stockastic.security.gateway-identity.header-name=X-Gateway-Request",
            "stockastic.security.gateway-identity.service-name=api-gateway",
            "stockastic.cors.allowed-origins=http://localhost:8080",
            "stockastic.provider.enabled=false",
            "stockastic.file.enabled=false",
            "stockastic.file.image-directory=./var/market-data/images",
            "stockastic.rate-limit.enabled=false",
            "stockastic.rate-limit.requests-per-minute=60",
            "stockastic.rate-limit.burst-capacity=20",
            "stockastic.schedule.enabled=false",
            "stockastic.schedule.price-refresh-cron=0 */5 * * * *",
            "stockastic.discovery.enabled=false",
            "stockastic.discovery.instance-id=market-data-service:8082",
            "stockastic.observability.correlation-header=X-Correlation-Id",
            "stockastic.observability.structured-logging=true",
            "stockastic.websocket.price-path=/ws/v1/market/prices",
            "stockastic.websocket.native-support=true",
            "stockastic.importer.enabled=false",
            "stockastic.importer.source=classpath:stock-catalog/stock-universe-200.json",
            "stockastic.importer.approved-provider=yahoo",
            "stockastic.importer.initial-catalog-size=200",
            "stockastic.importer.processing.batch-size=50",
            "stockastic.importer.processing.row-timeout-seconds=30"
    };

    private ApplicationContextRunner configuredRunner() {
        return new ApplicationContextRunner()
                .withPropertyValues(REQUIRED_PROPERTIES)
                .withUserConfiguration(ValidProperties.class);
    }

    @Test
    void bindsValidOptionalConfiguration() {
        configuredRunner().withPropertyValues(
                        "stockastic.provider.enabled=true",
                        "stockastic.provider.base-url=https://provider.invalid",
                        "stockastic.provider.api-key=test-key",
                        "stockastic.rate-limit.requests-per-minute=120")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(MarketDataProperties.class).getProvider().isEnabled()).isTrue();
                    assertThat(context.getBean(MarketDataProperties.class).getRateLimit().getRequestsPerMinute()).isEqualTo(120);
                });
    }

    @Test
    void bindsImporterProcessingLimits() {
        configuredRunner().withPropertyValues("stockastic.importer.processing.batch-size=7",
                        "stockastic.importer.processing.row-timeout-seconds=11")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var processing = context.getBean(MarketDataProperties.class).getImporter().getProcessing();
                    assertThat(processing.getBatchSize()).isEqualTo(7);
                    assertThat(processing.getRowTimeoutSeconds()).isEqualTo(11);
                });
    }

    @Test
    void bindsInitialQuotePolicyDefaultsWithoutSecrets() {
        configuredRunner().run(context -> {
            assertThat(context).hasNotFailed();
            var quote = context.getBean(MarketDataProperties.class).getQuote();
            assertThat(quote.isRedisAvailable()).isTrue();
            assertThat(quote.getCache().getFreshTtl()).isEqualTo(Duration.ofSeconds(60));
            assertThat(quote.getCache().getDelayedThreshold()).isEqualTo(Duration.ofMinutes(5));
            assertThat(quote.getCache().getStaleRetention()).isEqualTo(Duration.ofMinutes(15));
            assertThat(quote.getRefresh().getHardTimeout()).isEqualTo(Duration.ofSeconds(8));
            assertThat(quote.getRefresh().getFlightWait()).isEqualTo(Duration.ofSeconds(8));
            assertThat(quote.getRefresh().getFlightLease()).isEqualTo(Duration.ofSeconds(10));
            assertThat(quote.getRefresh().getProviderCooldown()).isEqualTo(Duration.ofSeconds(60));
            assertThat(quote.getProvider().getTimeout()).isEqualTo(Duration.ofSeconds(3));
            assertThat(quote.getProvider().getRetries()).isEqualTo(1);
            assertThat(quote.getProvider().getRetryBackoffCap()).isEqualTo(Duration.ofSeconds(1));
            assertThat(quote.getProvider().getRequestsPerSecond()).isEqualTo(2);
            assertThat(quote.getProvider().getMaxConcurrency()).isEqualTo(4);
            assertThat(quote.getProvider().getCircuitFailureThreshold()).isEqualTo(5);
            assertThat(quote.getProvider().getCircuitOpenDuration()).isEqualTo(Duration.ofSeconds(30));
        });
    }

    @Test
    void rejectsQuoteLeaseThatDoesNotExceedHardTimeout() {
        configuredRunner().withPropertyValues(
                        "stockastic.quote.refresh.hard-timeout=10s",
                        "stockastic.quote.refresh.flight-lease=10s")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void rejectsEnabledProviderWithoutSecret() {
        configuredRunner().withPropertyValues(
                        "stockastic.provider.enabled=true",
                        "stockastic.provider.base-url=https://provider.invalid")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void rejectsEnabledJwtWithoutIssuer() {
        configuredRunner().withPropertyValues("stockastic.security.jwt.enabled=true")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void rejectsGatewayOnlyWithoutToken() {
        configuredRunner().withPropertyValues("stockastic.security.gateway-identity.enabled=true")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void bindsGatewayIdentityConvention() {
        configuredRunner().withPropertyValues(
                        "stockastic.security.gateway-identity.enabled=true",
                        "stockastic.security.gateway-identity.header-name=X-Gateway-Request",
                        "stockastic.security.gateway-identity.service-name=api-gateway",
                        "stockastic.security.gateway-identity.token=test-token")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    MarketDataProperties.Security.GatewayIdentity identity = context
                            .getBean(MarketDataProperties.class).getSecurity().getGatewayIdentity();
                    assertThat(identity.getHeaderName()).isEqualTo("X-Gateway-Request");
                    assertThat(identity.getServiceName()).isEqualTo("api-gateway");
                });
    }

    @Test
    void rejectsDatabaseConfigurationWithoutPassword() {
        new ApplicationContextRunner()
                .withPropertyValues("spring.profiles.active=database",
                        "stockastic.database.url=jdbc:postgresql://localhost/db",
                        "stockastic.database.username=admin")
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("database"))
                .withUserConfiguration(DatabaseConfig.class)
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(MarketDataProperties.class)
    static class ValidProperties { }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(DatabaseProperties.class)
    static class DatabaseConfig { }
}
