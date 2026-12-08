package com.stockastic.tradingservice.audit;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class AuditRedactor {
    private static final Set<String> SAFE_STATE_KEYS = Set.of(
            "status", "state", "lifecycleState", "eligibility", "deliveryStatus", "settlementState", "reasonCode");
    private static final Set<String> SAFE_METADATA_KEYS = Set.of(
            "source", "operation", "transport", "eventType", "providerStatus", "jobName",
            "retryCount", "attempt", "batchSize", "dryRun", "redactionApplied");

    public RedactedData<Map<String, String>> redactState(Map<String, ?> input) {
        Map<String, String> output = new LinkedHashMap<>();
        boolean redacted = false;
        if (input != null) {
            for (Map.Entry<String, ?> entry : input.entrySet()) {
                if (!SAFE_STATE_KEYS.contains(entry.getKey()) || !(entry.getValue() instanceof String value)
                        || value.isBlank() || value.length() > 100) {
                    redacted = true;
                    continue;
                }
                output.put(entry.getKey(), value);
            }
        }
        return new RedactedData<>(Map.copyOf(output), redacted);
    }

    public RedactedData<Map<String, Object>> redactMetadata(Map<String, ?> input) {
        Map<String, Object> output = new LinkedHashMap<>();
        boolean redacted = false;
        if (input != null) {
            for (Map.Entry<String, ?> entry : input.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (!SAFE_METADATA_KEYS.contains(key) || !isSafeMetadataValue(key, value)) {
                    redacted = true;
                    continue;
                }
                output.put(key, value);
            }
        }
        return new RedactedData<>(Map.copyOf(output), redacted);
    }

    private boolean isSafeMetadataValue(String key, Object value) {
        if (value instanceof Boolean) {
            return key.equals("dryRun") || key.equals("redactionApplied");
        }
        if (value instanceof Integer integer) {
            return integer >= 0 && integer <= 1_000_000;
        }
        return value instanceof String string && !string.isBlank() && string.length() <= (key.equals("transport") ? 50 : 150);
    }

    public record RedactedData<T>(T value, boolean redactionApplied) {
    }
}
