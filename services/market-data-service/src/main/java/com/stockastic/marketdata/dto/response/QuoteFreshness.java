package com.stockastic.marketdata.dto.response;

/**
 * The presentation freshness assigned to a normalized quote snapshot.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public enum QuoteFreshness {
    LIVE,
    DELAYED,
    STALE,
    UNAVAILABLE
}
