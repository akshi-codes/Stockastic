package com.stockastic.portfolio.constants;

/**
 * Shared constants used across the Portfolio service.
 */
public final class PortfolioServiceConstants {

    private PortfolioServiceConstants() {
    }

    public static final String X_CORRELATION_ID_HEADER = "X-Correlation-Id";
    public static final String X_TRACE_ID_HEADER = "X-Trace-Id";
    public static final String X_REQUEST_ID_HEADER = "X-Request-Id";
    public static final String X_INTERNAL_SERVICE_TOKEN_HEADER = "X-Internal-Service-Token";
    public static final String X_DEADLINE_AT_HEADER = "X-Deadline-At";
    public static final String CONTRACT_VERSION_HEADER = "Contract-Version";
}
