package com.stockastic.tradingservice.constants;

/** Shared preview metric and logging values used by the trading service. */
public final class PreviewConstants {

    public static final String DECISION_ELIGIBLE = "eligible";
    public static final String DECISION_BUSINESS_REJECTED = "business-rejected";
    public static final String DECISION_DEPENDENCY_UNAVAILABLE = "dependency-unavailable";
    public static final String DECISION_INTERNAL_ERROR = "internal-error";

    public static final String DEPENDENCY_NONE = "none";
    public static final String RESULT_SUCCESS = "success";
    public static final String RESULT_REJECTED = "rejected";
    public static final String RESULT_UNAVAILABLE = "unavailable";
    public static final String RESULT_FAILURE = "failure";
    public static final String CORRELATION_ID_MDC_KEY = "correlationId";

    private PreviewConstants() {
        throw new IllegalStateException("Utility class");
    }
}
