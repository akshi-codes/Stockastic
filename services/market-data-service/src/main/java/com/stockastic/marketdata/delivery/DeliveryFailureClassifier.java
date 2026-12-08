package com.stockastic.marketdata.delivery;

/** Safe classification used by the producer worker and its diagnostics. */
public final class DeliveryFailureClassifier {
    private DeliveryFailureClassifier() {
    }

    public static Classification classify(Integer statusCode, boolean timeout, boolean deadlineExpired) {
        if (deadlineExpired) {
            return Classification.EXPIRED;
        }
        if (timeout || statusCode == null || statusCode == 429 || statusCode >= 500) {
            return Classification.TRANSIENT;
        }
        if (statusCode >= 400) {
            return Classification.BUSINESS;
        }
        return Classification.SUCCESS;
    }

    public enum Classification {
        SUCCESS,
        TRANSIENT,
        BUSINESS,
        EXPIRED
    }
}
