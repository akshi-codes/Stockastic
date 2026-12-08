package com.stockastic.tradingservice.service.impl;

import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;
import com.stockastic.tradingservice.dto.response.OrderPreviewResponse;
import com.stockastic.tradingservice.config.EligibilityOutcomeMetrics;
import com.stockastic.tradingservice.constants.PreviewConstants;
import com.stockastic.tradingservice.eligibility.EligibilityGuard;
import com.stockastic.tradingservice.exception.EligibilityBusinessException;
import com.stockastic.tradingservice.integration.DependencyUnavailableException;
import com.stockastic.tradingservice.service.OrderPreviewPolicy;
import com.stockastic.tradingservice.service.OrderPreviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;

/**
 * Service implementation responsible for generating read-only order previews.
 *
 * It evaluates order eligibility, applies the preview policy, handles business
 * and dependency-related failures, and records the outcome metrics.
 */
@Service
public class OrderPreviewServiceImpl implements OrderPreviewService {
    private final EligibilityGuard eligibilityGuard;
    private final OrderPreviewPolicy previewPolicy;
    private final EligibilityOutcomeMetrics metrics;

    /**
     * Creates the service with the eligibility guard and preview policy.
     *
     * Metrics collection is disabled by default when no metrics component
     * is provided.
     */
    public OrderPreviewServiceImpl(EligibilityGuard eligibilityGuard, OrderPreviewPolicy previewPolicy) {
        this(eligibilityGuard, previewPolicy, null);
    }

    /**
     * Creates the service with the eligibility guard, preview policy,
     * and optional outcome metrics component.
     */
    @Autowired
    public OrderPreviewServiceImpl(EligibilityGuard eligibilityGuard, OrderPreviewPolicy previewPolicy,
                                   EligibilityOutcomeMetrics metrics) {
        this.eligibilityGuard = eligibilityGuard;
        this.previewPolicy = previewPolicy;
        this.metrics = metrics;
    }

    /**
     * Generates a preview for the requested order.
     *
     * The method evaluates the request for eligibility, creates a preview
     * using the preview policy, records the result, and returns the preview
     * response.
     *
     * Business validation failures, dependency failures, and unexpected
     * runtime failures are recorded with different outcomes and then rethrown.
     */
    @Override
    public OrderPreviewResponse preview(OrderPreviewRequest request) {
        long started = System.nanoTime();
        try {
            return createPreview(request, started);
        } catch (EligibilityBusinessException failure) {
            recordBusinessRejection(started);
            throw failure;
        } catch (DependencyUnavailableException failure) {
            recordDependencyFailure(failure, started);
            throw failure;
        } catch (RuntimeException failure) {
            recordInternalFailure(started);
            throw failure;
        }
    }

    private OrderPreviewResponse createPreview(OrderPreviewRequest request, long started) {
        var evaluation = eligibilityGuard.evaluate(request);
        OrderPreviewResponse result = previewPolicy.preview(request, evaluation);
        recordOutcome(PreviewConstants.DECISION_ELIGIBLE, PreviewConstants.DEPENDENCY_NONE,
                PreviewConstants.RESULT_SUCCESS, 0, started, evaluation.subject().correlationId());
        return result;
    }

    private void recordBusinessRejection(long started) {
        recordOutcome(PreviewConstants.DECISION_BUSINESS_REJECTED, PreviewConstants.DEPENDENCY_NONE,
                PreviewConstants.RESULT_REJECTED, 0, started, null);
    }

    private void recordDependencyFailure(DependencyUnavailableException failure, long started) {
        recordOutcome(PreviewConstants.DECISION_DEPENDENCY_UNAVAILABLE,
                failure.kind().name().toLowerCase(Locale.ROOT),
                PreviewConstants.RESULT_UNAVAILABLE, failure.retryCount(), started, null);
    }

    private void recordInternalFailure(long started) {
        recordOutcome(PreviewConstants.DECISION_INTERNAL_ERROR, PreviewConstants.DEPENDENCY_NONE,
                PreviewConstants.RESULT_FAILURE, 0, started, null);
    }

    /** Records a preview outcome when metrics are configured. */
    private void recordOutcome(String decision, String dependency, String result, int retries, long started,
                               String correlationId) {
        if (metrics != null) {
            String effectiveCorrelation = correlationId == null
                    ? org.slf4j.MDC.get(PreviewConstants.CORRELATION_ID_MDC_KEY)
                    : correlationId;
            metrics.record(decision, dependency, Duration.ofNanos(System.nanoTime() - started), retries, result,
                    effectiveCorrelation);
        }
    }
}
