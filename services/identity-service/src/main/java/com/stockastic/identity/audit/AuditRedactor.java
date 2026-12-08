package com.stockastic.identity.audit;

import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

/** Applies the shared audit allowlists before any value reaches persistence. */
@Component
public class AuditRedactor {
    private static final Set<String> SAFE_STATE_KEYS = Set.of(
            "status", "state", "lifecycleState", "eligibility", "deliveryStatus", "settlementState", "reasonCode");
    private static final Set<String> SAFE_METADATA_KEYS = Set.of(
            "channel", "source", "attempt", "idempotencyKey", "eventId", "outboxId", "jobName", "jobRunId", "retryCount", "policyVersion", "reasonCode");

    public Map<String, String> state(Map<String, String> values) { return allow(values, SAFE_STATE_KEYS); }

    public Map<String, String> metadata(Map<String, String> values) { return allow(values, SAFE_METADATA_KEYS); }

    private Map<String, String> allow(Map<String, String> values, Set<String> allowed) {
        if (values == null || values.isEmpty()) return Map.of();
        return values.entrySet().stream()
                .filter(entry -> allowed.contains(entry.getKey()) && entry.getValue() != null)
                .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
