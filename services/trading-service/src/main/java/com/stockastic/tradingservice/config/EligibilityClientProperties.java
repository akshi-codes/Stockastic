package com.stockastic.tradingservice.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/** Configuration for read-only Identity and Market Data eligibility clients. */
@Validated
@ConfigurationProperties(prefix = "stockastic.trading.eligibility")
public record EligibilityClientProperties(
        String identityBaseUrl,
        String marketDataBaseUrl,
        Duration connectTimeout,
        Duration readTimeout,
        @Min(0) @Max(1) int maxRetries,
        boolean mockMode,
        Duration maxResponseAge) {

    public EligibilityClientProperties {
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(2) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(3) : readTimeout;
        maxResponseAge = maxResponseAge == null ? Duration.ofSeconds(30) : maxResponseAge;
    }

    @AssertTrue(message = "Eligibility client endpoints must be valid absolute HTTP(S) URLs when mock mode is disabled")
    public boolean isCompleteWhenLive() {
        return mockMode || isHttpUrl(identityBaseUrl) && isHttpUrl(marketDataBaseUrl);
    }

    @AssertTrue(message = "Eligibility client timeouts and response age must be positive")
    public boolean isTimeoutConfigurationValid() {
        return isPositive(connectTimeout) && isPositive(readTimeout) && isPositive(maxResponseAge);
    }

    private boolean isHttpUrl(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            return "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private boolean isPositive(Duration value) {
        return value != null && !value.isZero() && !value.isNegative();
    }
}
