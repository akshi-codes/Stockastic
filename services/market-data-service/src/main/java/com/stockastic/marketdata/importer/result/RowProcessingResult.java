package com.stockastic.marketdata.importer.result;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents the result of processing a single row in the stock import process, including the outcome, any conflict details, and the reason code.
 * 
 * @param outcome the outcome of processing the row
 * @param conflictDetail details of any conflict encountered during processing
 * @param reasonCode the reason code associated with the processing result
 */
public record RowProcessingResult(RowOutcome outcome, String conflictDetail, SafeReasonCode reasonCode) {
    public RowProcessingResult(RowOutcome outcome, String conflictDetail) {
        this(outcome, conflictDetail, SafeReasonCode.NONE);
    }
    public static RowProcessingResult of(RowOutcome outcome) { return new RowProcessingResult(outcome, null, SafeReasonCode.NONE); }
    public static RowProcessingResult rejected(RowOutcome outcome, SafeReasonCode reason, String detail) {
        return new RowProcessingResult(outcome, detail, reason);
    }
}
