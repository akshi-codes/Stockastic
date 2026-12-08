package com.stockastic.tradingservice.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Safe preview outcome metrics and diagnostics. Tags are bounded and contain no user/dependency data. */
@Component
public final class EligibilityOutcomeMetrics {
    private static final Logger LOGGER = LoggerFactory.getLogger(EligibilityOutcomeMetrics.class);
    private final MeterRegistry registry;

    public EligibilityOutcomeMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void record(String decisionCategory, String dependencyOutcome, Duration duration,
                       int retryCount, String finalResult, String correlationId) {
        String category = safeTag(decisionCategory, "unknown");
        String dependency = safeTag(dependencyOutcome, "none");
        String result = safeTag(finalResult, "unknown");
        registry.counter("trading.preview.outcomes", "decision", category,
                "dependency", dependency, "result", result).increment();
        registry.timer("trading.preview.duration", "decision", category, "result", result)
                .record(duration == null ? Duration.ZERO : duration);
        registry.counter("trading.preview.retries", "decision", category).increment(Math.max(0, retryCount));
        LOGGER.info("trading_preview_outcome decisionCategory={} dependencyOutcome={} durationMs={} retryCount={} finalResult={} correlationIdPresent={}",
                category, dependency, duration == null ? 0 : duration.toMillis(), Math.max(0, retryCount), result,
                correlationId != null && !correlationId.isBlank());
    }

    private String safeTag(String value, String fallback) {
        if (value == null || value.isBlank() || value.length() > 40 || !value.matches("[A-Za-z0-9_.-]+")) {
            return fallback;
        }
        return value;
    }
}
