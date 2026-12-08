package com.stockastic.tradingservice.config;

import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Central safe-field policy for structured diagnostics. */
@Configuration(proxyBeanMethods = false)
public class StructuredLoggingConfig {
    public static final Set<String> REDACTED_FIELDS = Set.of(
            "authorization", "bearerToken", "credential", "credentials", "dependencyPayload",
            "internalServiceToken", "X-Internal-Service-Token", "xInternalServiceToken", "kycStatus",
            "password", "providerPayload", "refreshToken", "secret", "token");

    public static Map<String, Object> redact(Map<String, ?> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return values.entrySet().stream()
                .filter(entry -> !REDACTED_FIELDS.contains(entry.getKey()))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
