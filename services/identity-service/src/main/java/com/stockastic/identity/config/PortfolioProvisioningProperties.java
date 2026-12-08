package com.stockastic.identity.config;

import java.net.URI;
import java.time.Duration;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("identity.portfolio")
public record PortfolioProvisioningProperties(
        String baseUrl, @NotBlank String serviceId, Duration connectTimeout, Duration readTimeout) {
    public PortfolioProvisioningProperties {
        baseUrl = baseUrl == null ? "" : baseUrl.trim();
        serviceId = serviceId == null ? "portfolio-service" : serviceId;
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(2) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(3) : readTimeout;
    }

    @AssertTrue(message = "Portfolio requires an HTTP(S) origin and timeouts between zero and ten seconds")
    public boolean isValid() {
        if (connectTimeout.isZero() || connectTimeout.isNegative() || connectTimeout.compareTo(Duration.ofSeconds(10)) > 0
                || readTimeout.isZero() || readTimeout.isNegative() || readTimeout.compareTo(Duration.ofSeconds(10)) > 0) {
            return false;
        }
        if (baseUrl.isBlank()) return true;
        try {
            URI uri = URI.create(baseUrl);
            return ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null
                    && uri.getQuery() == null && uri.getFragment() == null
                    && (uri.getPath().isEmpty() || "/".equals(uri.getPath()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
