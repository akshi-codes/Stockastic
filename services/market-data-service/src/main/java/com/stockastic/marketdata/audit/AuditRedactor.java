package com.stockastic.marketdata.audit;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class AuditRedactor {
    private static final Set<String> STATE_KEYS = Set.of("status", "state", "lifecycleState", "eligibility",
            "deliveryStatus", "settlementState", "reasonCode");
    private static final Set<String> METADATA_KEYS = Set.of("source", "operation", "transport", "eventType",
            "providerStatus", "jobName", "retryCount", "attempt", "batchSize", "dryRun", "redactionApplied",
            "catalogVersion", "sourceFingerprint", "totalRows", "successfulRows", "rejectedRows", "insertedRows",
            "unchangedRows", "preservedRows", "conflictRows", "outcome", "correlationId", "retryable", "actorType",
            "target", "schemaVersion", "safeReasons", "preservationDetails", "rejectedDetails");

    public Map<String, String> redactState(Map<String, ?> input) {
        Map<String, String> result = new LinkedHashMap<>();
        if (input == null) return result;
        input.forEach((key, value) -> {
            if (STATE_KEYS.contains(key) && value instanceof String text && !text.isBlank() && text.length() <= 100) {
                result.put(key, text);
            }
        });
        return Map.copyOf(result);
    }

    public Map<String, Object> redactMetadata(Map<String, ?> input) {
        Map<String, Object> result = new LinkedHashMap<>();
        boolean redacted = false;
        if (input != null) {
            for (Map.Entry<String, ?> entry : input.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (!METADATA_KEYS.contains(key) || !safeMetadataValue(key, value)) {
                    redacted = true;
                    continue;
                }
                result.put(key, value);
            }
        }
        if (redacted) result.put("redactionApplied", true);
        return Map.copyOf(result);
    }

    private boolean safeMetadataValue(String key, Object value) {
        if (value instanceof String text) return !text.isBlank() && text.length() <= (key.equals("transport") ? 50 : 150);
        if (value instanceof Boolean) return true;
        if (value instanceof Integer number) return number >= 0 && number <= 1_000_000;
        if (value instanceof Long number) return number >= 0 && number <= 1_000_000;
        if (value instanceof Iterable<?> values) {
            int count = 0;
            for (Object item : values) {
                if (!(item instanceof String text) || text.isBlank() || text.length() > 150 || ++count > 200) return false;
            }
            return true;
        }
        return false;
    }
}
