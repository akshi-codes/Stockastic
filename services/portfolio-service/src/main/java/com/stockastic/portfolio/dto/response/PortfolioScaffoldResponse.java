package com.stockastic.portfolio.dto.response;

import java.time.Instant;
import java.util.UUID;


/**
 * Represents the response containing portfolio scaffold details.
 *
 * @param id the unique identifier of the portfolio scaffold
 * @param serviceName the name of the service associated with the portfolio scaffold
 * @param reference the reference identifier for the portfolio scaffold
 * @param status the status of the portfolio scaffold
 * @param createdAtUtc the timestamp when the portfolio scaffold was created
 */
public record PortfolioScaffoldResponse(
        UUID id,
        String serviceName,
        String reference,
        String status,
        Instant createdAtUtc) {
}
