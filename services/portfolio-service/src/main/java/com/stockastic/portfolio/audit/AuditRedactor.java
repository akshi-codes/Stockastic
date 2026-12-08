package com.stockastic.portfolio.audit;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Applies the v1 safe-state and operational-metadata allowlists before persistence. */
public class AuditRedactor {

    private static final Set<String> STATE_KEYS = Set.of(
            "status", "state", "lifecycleState", "eligibility", "deliveryStatus", "settlementState", "reasonCode");
    private static final Set<String> METADATA_KEYS = Set.of(
            "source", "operation", "transport", "eventType", "providerStatus", "jobName",
            "retryCount", "attempt", "batchSize", "dryRun", "redactionApplied");
    private static final Set<String> PROHIBITED_TERMS = Set.of(
            "password", "access token", "refresh token", "otp", "api key", "secret", "pan", "aadhaar",
            "kyc", "bank account", "stack trace", "jdbc", "sql", "authorization");

    public RedactedPayload redact(AuditEventRequest request) {
        SanitizedMap before = sanitizeState(request.beforeData());
        SanitizedMap after = sanitizeState(request.afterData());
        SanitizedMap metadata = sanitizeMetadata(request.metadata());
        boolean redactionApplied = before.redacted() || after.redacted() || metadata.redacted();
        Map<String, Object> safeMetadata = new LinkedHashMap<>(metadata.values());
        if (redactionApplied) {
            safeMetadata.put("redactionApplied", true);
        }
        return new RedactedPayload(
                before.values().isEmpty() ? null : toStringMap(before.values()),
                after.values().isEmpty() ? null : toStringMap(after.values()),
                safeMetadata,
                redactionApplied);
    }

    private SanitizedMap sanitizeState(Map<String, ?> input) {
        Map<String, Object> safe = new LinkedHashMap<>();
        boolean redacted = input != null;
        if (input != null) {
            for (Map.Entry<String, ?> entry : input.entrySet()) {
                Object value = entry.getValue();
                if (STATE_KEYS.contains(entry.getKey()) && value instanceof String string
                        && string.length() <= 100 && !containsProhibitedTerm(string)) {
                    safe.put(entry.getKey(), string);
                } else {
                    redacted = true;
                }
            }
        }
        return new SanitizedMap(safe, redacted && safe.size() != (input == null ? 0 : input.size()));
    }

    private SanitizedMap sanitizeMetadata(Map<String, ?> input) {
        Map<String, Object> safe = new LinkedHashMap<>();
        boolean redacted = input != null;
        if (input != null) {
            for (Map.Entry<String, ?> entry : input.entrySet()) {
                if (!METADATA_KEYS.contains(entry.getKey()) || !isSafeMetadataValue(entry.getKey(), entry.getValue())) {
                    continue;
                }
                safe.put(entry.getKey(), entry.getValue());
            }
        }
        return new SanitizedMap(safe, redacted && safe.size() != (input == null ? 0 : input.size()));
    }

    private boolean isSafeMetadataValue(String key, Object value) {
        if (value instanceof String string) {
            return string.length() <= metadataMaxLength(key) && !containsProhibitedTerm(string);
        }
        if (value instanceof Boolean) {
            return true;
        }
        if (value instanceof Integer integer) {
            return integer >= 0 && integer <= 1_000_000;
        }
        if (value instanceof Long number) {
            return number >= 0 && number <= 1_000_000;
        }
        return false;
    }

    private int metadataMaxLength(String key) {
        return switch (key) {
            case "transport" -> 50;
            case "eventType" -> 150;
            default -> 100;
        };
    }

    private boolean containsProhibitedTerm(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return PROHIBITED_TERMS.stream().anyMatch(normalized::contains);
    }

    private Map<String, String> toStringMap(Map<String, Object> values) {
        Map<String, String> result = new LinkedHashMap<>();
        values.forEach((key, value) -> result.put(key, (String) value));
        return result;
    }

    public record RedactedPayload(
            Map<String, String> beforeData,
            Map<String, String> afterData,
            Map<String, Object> metadata,
            boolean redactionApplied) {
    }

    private record SanitizedMap(Map<String, Object> values, boolean redacted) {
    }
}
